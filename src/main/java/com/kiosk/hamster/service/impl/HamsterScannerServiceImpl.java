package com.kiosk.hamster.service.impl;

import com.kiosk.hamster.config.HamsterProperties;
import com.kiosk.hamster.dto.DeviceInfoResponse;
import com.kiosk.hamster.dto.FingerprintCaptureRequest;
import com.kiosk.hamster.dto.FingerprintDataDto;
import com.kiosk.hamster.dto.FingerprintVerifyRequest;
import com.kiosk.hamster.dto.FingerprintVerifyResponse;
import com.kiosk.hamster.exception.HamsterScannerException;
import com.kiosk.hamster.native_lib.NativeDllLoader;
import com.kiosk.hamster.service.HamsterScannerService;
import com.nitgen.SDK.BSP.NBioBSPJNI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

@Service
@ConditionalOnProperty(prefix = "hamster.scanner", name = "mock-enabled", havingValue = "false", matchIfMissing = true)
public class HamsterScannerServiceImpl implements HamsterScannerService {

    private static final Logger log = LoggerFactory.getLogger(HamsterScannerServiceImpl.class);

    private final HamsterProperties properties;
    private final NativeDllLoader nativeDllLoader;
    private final ReentrantLock hardwareLock = new ReentrantLock(true);

    public HamsterScannerServiceImpl(HamsterProperties properties, NativeDllLoader nativeDllLoader) {
        this.properties = properties;
        this.nativeDllLoader = nativeDllLoader;
    }

    @Override
    public FingerprintDataDto captureFingerprint(FingerprintCaptureRequest request) {
        log.info("Received fingerprint capture request: {}", request);
        long startTime = System.currentTimeMillis();

        int timeoutMs = resolveTimeout(request);
        int quality = (request != null && request.getQuality() != null && request.getQuality() > 0)
                ? request.getQuality()
                : properties.getImageQuality();
        String format = resolveImageFormat(request);
        int winStyle = (request != null && request.getWindowStyle() != null)
                ? request.getWindowStyle()
                : properties.getWindowStyle();
        int purpose = (request != null && request.getPurpose() != null)
                ? request.getPurpose()
                : NBioBSPJNI.FIR_PURPOSE.VERIFY;
        boolean saveToDisk = (request != null && request.getSaveToDisk() != null)
                ? request.getSaveToDisk()
                : properties.isSaveToDisk();
        String customFilename = (request != null) ? request.getFilename() : null;

        boolean lockAcquired = false;
        NBioBSPJNI bsp = null;
        NBioBSPJNI.FIR_HANDLE hNewFIR = null;
        NBioBSPJNI.FIR_HANDLE hAuditFIR = null;

        try {
            // Lock hardware so multiple concurrent HTTP requests don't collide
            lockAcquired = hardwareLock.tryLock((timeoutMs / 1000L) + 5, TimeUnit.SECONDS);
            if (!lockAcquired) {
                throw new HamsterScannerException(
                        "Nitgen Hamster scanner is currently in use by another request. Please try again.",
                        409, HttpStatus.CONFLICT
                );
            }

            bsp = new NBioBSPJNI();
            configureInitInfo(bsp, quality);

            log.debug("Opening Nitgen Hamster fingerprint scanner...");
            openDeviceInstance(bsp);

            hNewFIR = bsp.new FIR_HANDLE();
            hAuditFIR = bsp.new FIR_HANDLE();

            NBioBSPJNI.WINDOW_OPTION windowOption = bsp.new WINDOW_OPTION();
            windowOption.WindowStyle = (winStyle == 0)
                    ? NBioBSPJNI.WINDOW_STYLE.POPUP
                    : NBioBSPJNI.WINDOW_STYLE.INVISIBLE;

            log.info("Prompting finger placement on Nitgen Hamster (timeout: {} ms, quality: {}, style: {})...",
                    timeoutMs, quality, winStyle);

            int captureResult = bsp.Capture(purpose, hNewFIR, timeoutMs, hAuditFIR, windowOption);
            log.info("Nitgen Hamster Capture returned status code: {}", captureResult);

            if (captureResult != NBioBSPJNI.ERROR.NBioAPIERROR_NONE || bsp.IsErrorOccured()) {
                int errCode = bsp.GetErrorCode();
                String errMsg = mapErrorCodeToMessage(errCode);
                log.warn("Capture failed with Nitgen error code: {} ({})", errCode, errMsg);
                throw new HamsterScannerException(
                        "Fingerprint capture failed: " + errMsg,
                        errCode,
                        HamsterScannerException.resolveHttpStatus(errCode)
                );
            }

            // 1. Extract Biometric FIR text template
            NBioBSPJNI.FIR_TEXTENCODE textSavedFIR = bsp.new FIR_TEXTENCODE();
            bsp.GetTextFIRFromHandle(hNewFIR, textSavedFIR);
            String textFIR = textSavedFIR.TextFIR;
            log.info("Biometric TextFIR extracted successfully (length: {} chars)", (textFIR != null ? textFIR.length() : 0));

            // 2. Export Audit / Raw grayscale image data
            NBioBSPJNI.Export objExportEngine = bsp.new Export();
            NBioBSPJNI.INPUT_FIR inputFIRExportAudit = bsp.new INPUT_FIR();
            inputFIRExportAudit.SetFIRHandle(hAuditFIR);
            NBioBSPJNI.Export.AUDIT exportAudit = objExportEngine.new AUDIT();
            objExportEngine.ExportAudit(inputFIRExportAudit, exportAudit);

            if (bsp.IsErrorOccured() || exportAudit.FingerData == null || exportAudit.FingerData.length == 0) {
                int errCode = bsp.GetErrorCode();
                log.error("ExportAudit failed with Nitgen error code: {}", errCode);
                throw new HamsterScannerException("Failed to export fingerprint image audit data: " + mapErrorCodeToMessage(errCode), errCode);
            }

            int imgWidth = exportAudit.ImageWidth;
            int imgHeight = exportAudit.ImageHeight;
            byte[] rawPixels = exportAudit.FingerData[0].Template[0].Data;

            if (rawPixels == null || rawPixels.length == 0 || imgWidth <= 0 || imgHeight <= 0) {
                throw new HamsterScannerException("Invalid raw image payload received from fingerprint sensor.", 500, HttpStatus.INTERNAL_SERVER_ERROR);
            }

            log.info("Constructing BufferedImage ({}x{} pixels, raw size: {} bytes)...", imgWidth, imgHeight, rawPixels.length);
            BufferedImage bufferedImage = new BufferedImage(imgWidth, imgHeight, BufferedImage.TYPE_BYTE_GRAY);
            bufferedImage.getRaster().setDataElements(0, 0, imgWidth, imgHeight, rawPixels);

            // 3. Convert image to requested format (PNG / JPG / BMP)
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, format, baos);
            byte[] imageBytes = baos.toByteArray();

            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mimeType = "jpg".equalsIgnoreCase(format) || "jpeg".equalsIgnoreCase(format) ? "image/jpeg" : ("image/" + format.toLowerCase());
            String dataUrl = "data:" + mimeType + ";base64," + base64Image;
            long durationMs = System.currentTimeMillis() - startTime;

            // 4. Optionally save to server disk
            String savedFilePath = null;
            if (saveToDisk) {
                savedFilePath = saveImageToDisk(imageBytes, customFilename, format);
            }

            return FingerprintDataDto.builder()
                    .fingerprintDataUrl(dataUrl)
                    .imageBase64(base64Image)
                    .textFir(textFIR)
                    .imageWidth(imgWidth)
                    .imageHeight(imgHeight)
                    .imageSizeBytes(imageBytes.length)
                    .imageFormat(format.toLowerCase())
                    .savedFilePath(savedFilePath)
                    .durationMs(durationMs)
                    .captureTime(LocalDateTime.now())
                    .build();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HamsterScannerException("Fingerprint capture operation was interrupted.", 500, HttpStatus.INTERNAL_SERVER_ERROR);
        } catch (IOException e) {
            log.error("Image processing error: {}", e.getMessage(), e);
            throw new HamsterScannerException("Failed to encode fingerprint image: " + e.getMessage(), 500, HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            if (bsp != null) {
                try {
                    if (hNewFIR != null) hNewFIR.dispose();
                    if (hAuditFIR != null) hAuditFIR.dispose();
                    bsp.CloseDevice();
                    bsp.dispose();
                } catch (Exception ex) {
                    log.warn("Error during device cleanup: {}", ex.getMessage());
                }
            }
            if (lockAcquired) {
                hardwareLock.unlock();
            }
        }
    }

    @Override
    public byte[] captureFingerprintRawImage(FingerprintCaptureRequest request) {
        FingerprintDataDto dto = captureFingerprint(request);
        return Base64.getDecoder().decode(dto.getImageBase64());
    }

    @Override
    public FingerprintVerifyResponse verifyMatch(FingerprintVerifyRequest request) {
        log.info("Received fingerprint verify request");
        long startTime = System.currentTimeMillis();

        if (request == null || request.getTemplate1() == null || request.getTemplate1().trim().isEmpty()) {
            throw new HamsterScannerException("template1 (FIR string) is required for verification.", 400, HttpStatus.BAD_REQUEST);
        }

        boolean lockAcquired = false;
        NBioBSPJNI bsp = null;
        try {
            lockAcquired = hardwareLock.tryLock(15, TimeUnit.SECONDS);
            if (!lockAcquired) {
                throw new HamsterScannerException("Nitgen scanner is currently in use. Please try again.", 409, HttpStatus.CONFLICT);
            }

            bsp = new NBioBSPJNI();

            // Scenario A: 1:1 Matching between template1 and template2
            if (request.getTemplate2() != null && !request.getTemplate2().trim().isEmpty()) {
                NBioBSPJNI.INPUT_FIR fir1 = bsp.new INPUT_FIR();
                NBioBSPJNI.FIR_TEXTENCODE textSaved1 = bsp.new FIR_TEXTENCODE();
                textSaved1.TextFIR = request.getTemplate1().trim();
                fir1.SetTextFIR(textSaved1);

                NBioBSPJNI.INPUT_FIR fir2 = bsp.new INPUT_FIR();
                NBioBSPJNI.FIR_TEXTENCODE textSaved2 = bsp.new FIR_TEXTENCODE();
                textSaved2.TextFIR = request.getTemplate2().trim();
                fir2.SetTextFIR(textSaved2);

                Boolean bResult = Boolean.FALSE;
                int matchResult = bsp.VerifyMatch(fir1, fir2, bResult, null);
                long durationMs = System.currentTimeMillis() - startTime;

                if (matchResult != NBioBSPJNI.ERROR.NBioAPIERROR_NONE || bsp.IsErrorOccured()) {
                    int errCode = bsp.GetErrorCode();
                    throw new HamsterScannerException("Template matching error: " + mapErrorCodeToMessage(errCode), errCode);
                }

                boolean isMatched = Boolean.TRUE.equals(bResult);
                return FingerprintVerifyResponse.builder()
                        .matched(isMatched)
                        .details(isMatched ? "Fingerprint templates matched successfully" : "Fingerprint templates did not match")
                        .durationMs(durationMs)
                        .build();
            } else {
                // Scenario B: Live verify template1 against freshly captured finger
                int timeoutMs = (request.getTimeoutSeconds() != null && request.getTimeoutSeconds() > 0)
                        ? request.getTimeoutSeconds() * 1000
                        : properties.getTimeoutMs();

                openDeviceInstance(bsp);

                NBioBSPJNI.INPUT_FIR fir1 = bsp.new INPUT_FIR();
                NBioBSPJNI.FIR_TEXTENCODE textSaved1 = bsp.new FIR_TEXTENCODE();
                textSaved1.TextFIR = request.getTemplate1().trim();
                fir1.SetTextFIR(textSaved1);

                NBioBSPJNI.WINDOW_OPTION windowOption = bsp.new WINDOW_OPTION();
                windowOption.WindowStyle = (properties.getWindowStyle() == 0)
                        ? NBioBSPJNI.WINDOW_STYLE.POPUP
                        : NBioBSPJNI.WINDOW_STYLE.INVISIBLE;

                Boolean bResult = Boolean.FALSE;
                int verifyResult = bsp.Verify(fir1, bResult, null, timeoutMs, null, windowOption);
                long durationMs = System.currentTimeMillis() - startTime;

                if (verifyResult != NBioBSPJNI.ERROR.NBioAPIERROR_NONE || bsp.IsErrorOccured()) {
                    int errCode = bsp.GetErrorCode();
                    throw new HamsterScannerException("Live verification failed: " + mapErrorCodeToMessage(errCode),
                            errCode, HamsterScannerException.resolveHttpStatus(errCode));
                }

                boolean isMatched = Boolean.TRUE.equals(bResult);
                return FingerprintVerifyResponse.builder()
                        .matched(isMatched)
                        .details(isMatched ? "Live finger verified and matched with template" : "Live finger did not match template")
                        .durationMs(durationMs)
                        .build();
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new HamsterScannerException("Verification operation interrupted.", 500, HttpStatus.INTERNAL_SERVER_ERROR);
        } finally {
            if (bsp != null) {
                try {
                    bsp.CloseDevice();
                    bsp.dispose();
                } catch (Exception ignored) {}
            }
            if (lockAcquired) {
                hardwareLock.unlock();
            }
        }
    }

    @Override
    public DeviceInfoResponse getDeviceInfo() {
        boolean lockAcquired = false;
        NBioBSPJNI bsp = null;
        try {
            lockAcquired = hardwareLock.tryLock(5, TimeUnit.SECONDS);
            if (!lockAcquired) {
                return DeviceInfoResponse.builder()
                        .connected(true)
                        .description("Nitgen device is currently busy handling another request")
                        .build();
            }

            bsp = new NBioBSPJNI();
            String sdkVersion = bsp.GetVersion();

            NBioBSPJNI.DEVICE_ENUM_INFO enumInfo = bsp.new DEVICE_ENUM_INFO();
            bsp.EnumerateDevice(enumInfo);

            List<String> deviceList = new ArrayList<>();
            int count = enumInfo.DeviceCount;
            if (enumInfo.DeviceInfo != null) {
                for (NBioBSPJNI.DEVICE_INFO_EX info : enumInfo.DeviceInfo) {
                    if (info != null) {
                        deviceList.add((info.Name != null ? info.Name : "Nitgen Device") + " (ID: " + info.DeviceID + ", NameID: " + info.NameID + ")");
                    }
                }
            }

            int openStatus = openDeviceInstance(bsp);
            boolean connected = (openStatus == NBioBSPJNI.ERROR.NBioAPIERROR_NONE && !bsp.IsErrorOccured());

            NBioBSPJNI.DEVICE_INFO devInfo = bsp.new DEVICE_INFO();
            if (connected) {
                bsp.GetDeviceInfo(devInfo);
            }

            String devName = (enumInfo.DeviceInfo != null && enumInfo.DeviceInfo.length > 0 && enumInfo.DeviceInfo[0].Name != null)
                    ? enumInfo.DeviceInfo[0].Name
                    : "Nitgen Hamster / eNBioScan Optical Scanner";

            String devDesc = (enumInfo.DeviceInfo != null && enumInfo.DeviceInfo.length > 0 && enumInfo.DeviceInfo[0].Description != null)
                    ? enumInfo.DeviceInfo[0].Description
                    : "Nitgen Biometric Fingerprint Device";

            return DeviceInfoResponse.builder()
                    .connected(connected)
                    .deviceCount(count)
                    .openedDeviceId((int) bsp.GetOpenedDeviceID())
                    .deviceName(devName)
                    .description(devDesc)
                    .sdkVersion(sdkVersion)
                    .imageWidth(devInfo.ImageWidth)
                    .imageHeight(devInfo.ImageHeight)
                    .brightness(devInfo.Brightness)
                    .contrast(devInfo.Contrast)
                    .gain(devInfo.Gain)
                    .detectedDevices(deviceList)
                    .build();

        } catch (Exception e) {
            log.warn("Error while retrieving device info: {}", e.getMessage());
            return DeviceInfoResponse.builder()
                    .connected(false)
                    .description("Failed to query device: " + e.getMessage())
                    .build();
        } finally {
            if (bsp != null) {
                try {
                    bsp.CloseDevice();
                    bsp.dispose();
                } catch (Exception ignored) {}
            }
            if (lockAcquired) {
                hardwareLock.unlock();
            }
        }
    }

    @Override
    public boolean pingDevice() {
        if (!hardwareLock.tryLock()) {
            return true; // Device is actively serving another request
        }
        NBioBSPJNI bsp = null;
        try {
            bsp = new NBioBSPJNI();
            int status = openDeviceInstance(bsp);
            return (status == NBioBSPJNI.ERROR.NBioAPIERROR_NONE && !bsp.IsErrorOccured());
        } catch (Exception e) {
            log.warn("Device ping failed: {}", e.getMessage());
            return false;
        } finally {
            if (bsp != null) {
                try {
                    bsp.CloseDevice();
                    bsp.dispose();
                } catch (Exception ignored) {}
            }
            hardwareLock.unlock();
        }
    }

    private void configureInitInfo(NBioBSPJNI bsp, int quality) {
        NBioBSPJNI.INIT_INFO_0 initInfo = bsp.new INIT_INFO_0();
        initInfo.IdentifyImageQuality = quality;
        initInfo.VerifyImageQuality = quality;
        initInfo.EnrollImageQuality = quality;
        bsp.SetInitInfo(initInfo);
    }

    private int openDeviceInstance(NBioBSPJNI bsp) {
        NBioBSPJNI.DEVICE_ENUM_INFO enumInfo = bsp.new DEVICE_ENUM_INFO();
        bsp.EnumerateDevice(enumInfo);

        int openStatus;
        if (enumInfo.DeviceCount > 0 && enumInfo.DeviceInfo != null && enumInfo.DeviceInfo.length > 0) {
            openStatus = bsp.OpenDevice(enumInfo.DeviceInfo[0].NameID, enumInfo.DeviceInfo[0].Instance);
        } else {
            openStatus = bsp.OpenDevice((short) properties.getDeviceId(), (short) 0);
        }

        if (openStatus != NBioBSPJNI.ERROR.NBioAPIERROR_NONE || bsp.IsErrorOccured()) {
            int errCode = bsp.GetErrorCode();
            String msg = mapErrorCodeToMessage(errCode);
            log.warn("Failed to open Nitgen device (status: {}, errCode: {}): {}", openStatus, errCode, msg);
            throw new HamsterScannerException(
                    "Failed to open Nitgen Hamster fingerprint device (" + msg + "). Please verify USB connection and drivers.",
                    errCode,
                    HttpStatus.SERVICE_UNAVAILABLE
            );
        }
        return openStatus;
    }

    private int resolveTimeout(FingerprintCaptureRequest request) {
        if (request != null) {
            if (request.getTimeoutSeconds() != null && request.getTimeoutSeconds() > 0) {
                return request.getTimeoutSeconds() * 1000;
            }
            if (request.getTimeoutMs() != null && request.getTimeoutMs() > 0) {
                return request.getTimeoutMs();
            }
        }
        return properties.getTimeoutMs();
    }

    private String resolveImageFormat(FingerprintCaptureRequest request) {
        if (request != null && request.getImageFormat() != null && !request.getImageFormat().trim().isEmpty()) {
            String fmt = request.getImageFormat().trim().toLowerCase();
            if (fmt.contains("jpg") || fmt.contains("jpeg")) return "jpg";
            if (fmt.contains("bmp")) return "bmp";
            return "png";
        }
        return properties.getImageFormat();
    }

    private String saveImageToDisk(byte[] imageBytes, String customFilename, String format) {
        try {
            String dirPath = properties.getOutputDir();
            Files.createDirectories(Paths.get(dirPath));

            String ext = format.toLowerCase().contains("jpg") ? "jpg" : format.toLowerCase();
            String filename = (customFilename != null && !customFilename.trim().isEmpty())
                    ? customFilename.trim()
                    : "fingerprint_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS")) + "." + ext;

            File targetFile = new File(dirPath, filename);
            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                fos.write(imageBytes);
                fos.flush();
            }
            log.info("Saved fingerprint image to disk: {}", targetFile.getAbsolutePath());
            return targetFile.getAbsolutePath();
        } catch (IOException e) {
            log.error("Failed to save fingerprint image to disk: {}", e.getMessage(), e);
            return null;
        }
    }

    private String mapErrorCodeToMessage(int code) {
        switch (code) {
            case NBioBSPJNI.ERROR.NBioAPIERROR_NONE:
                return "Success";
            case NBioBSPJNI.ERROR.NBioAPIERROR_DEVICE_OPEN_FAIL:
                return "Device open failed (device not detected or in use)";
            case NBioBSPJNI.ERROR.NBioAPIERROR_DEVICE_ALREADY_OPENED:
                return "Device is already opened";
            case NBioBSPJNI.ERROR.NBioAPIERROR_DEVICE_NOT_OPENED:
                return "Device is not opened";
            case NBioBSPJNI.ERROR.NBioAPIERROR_DEVICE_LOST_DEVICE:
                return "Device lost or disconnected during operation";
            case NBioBSPJNI.ERROR.NBioAPIERROR_DEVICE_DLL_LOAD_FAIL:
                return "Nitgen native device driver DLL failed to load";
            case NBioBSPJNI.ERROR.NBioAPIERROR_CAPTURE_TIMEOUT:
                return "Fingerprint capture timed out (no finger placed within timeout period)";
            case NBioBSPJNI.ERROR.NBioAPIERROR_USER_CANCEL:
                return "Capture operation cancelled by user";
            case NBioBSPJNI.ERROR.NBioAPIERROR_CAPTURE_FAKE_SUSPICIOUS:
                return "Fake or suspicious finger detected";
            case NBioBSPJNI.ERROR.NBioAPIERROR_INVALID_HANDLE:
                return "Invalid FIR handle";
            case NBioBSPJNI.ERROR.NBioAPIERROR_INVALID_TEMPLATE:
                return "Invalid fingerprint template format";
            default:
                return "Nitgen BSP error code: " + code;
        }
    }
}
