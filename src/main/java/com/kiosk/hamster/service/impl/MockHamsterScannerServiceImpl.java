package com.kiosk.hamster.service.impl;

import com.kiosk.hamster.config.HamsterProperties;
import com.kiosk.hamster.dto.DeviceInfoResponse;
import com.kiosk.hamster.dto.FingerprintCaptureRequest;
import com.kiosk.hamster.dto.FingerprintDataDto;
import com.kiosk.hamster.dto.FingerprintVerifyRequest;
import com.kiosk.hamster.dto.FingerprintVerifyResponse;
import com.kiosk.hamster.exception.HamsterScannerException;
import com.kiosk.hamster.service.HamsterScannerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.Random;
import java.util.UUID;

/**
 * Mock / Simulated implementation of HamsterScannerService for development and testing
 * when physical Nitgen Hamster hardware or 32-bit native DLLs are unavailable.
 */
@Service
@ConditionalOnProperty(prefix = "hamster.scanner", name = "mock-enabled", havingValue = "true")
public class MockHamsterScannerServiceImpl implements HamsterScannerService {

    private static final Logger log = LoggerFactory.getLogger(MockHamsterScannerServiceImpl.class);

    private static final String MOCK_FIR_PREFIX = "4E495447454E00000100000000000104";
    private static final int DEFAULT_WIDTH = 260;
    private static final int DEFAULT_HEIGHT = 300;
    private static final String IMAGE_RESOURCE_PATH = "classpath:images/*";
    private static final Random RANDOM = new Random();

    private final HamsterProperties properties;
    private final PathMatchingResourcePatternResolver resourceResolver = new PathMatchingResourcePatternResolver();

    public MockHamsterScannerServiceImpl(HamsterProperties properties) {
        this.properties = properties;
        log.info("====================================================================");
        log.info("  MOCK Nitgen Hamster Scanner Service is active (Dev / Test Mode)  ");
        log.info("====================================================================");
    }

    @Override
    public FingerprintDataDto captureFingerprint(FingerprintCaptureRequest request) {
        log.info("[MOCK] Simulating fingerprint capture request: {}", request);
        long startTime = System.currentTimeMillis();

        int delay = properties.getMockDelayMs() > 0 ? properties.getMockDelayMs() : 500;
        simulateDelay(delay);

        String format = resolveImageFormat(request);
        boolean saveToDisk = (request != null && request.getSaveToDisk() != null)
                ? request.getSaveToDisk()
                : properties.isSaveToDisk();
        String customFilename = (request != null) ? request.getFilename() : null;

        try {
            // Generate synthetic biometric fingerprint image
            BufferedImage image = generateMockFingerprintImage(DEFAULT_WIDTH, DEFAULT_HEIGHT);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, format, baos);
            byte[] imageBytes = baos.toByteArray();

            String base64Image = Base64.getEncoder().encodeToString(imageBytes);
            String mimeType = "jpg".equalsIgnoreCase(format) || "jpeg".equalsIgnoreCase(format)
                    ? "image/jpeg"
                    : ("image/" + format.toLowerCase());
            String dataUrl = "data:" + mimeType + ";base64," + base64Image;

            // Generate realistic mock TextFIR template
            String textFir = generateMockTextFir();

            String savedFilePath = null;
            if (saveToDisk) {
                savedFilePath = saveImageToDisk(imageBytes, customFilename, format);
            }

            long durationMs = System.currentTimeMillis() - startTime;
            log.info("[MOCK] Fingerprint simulated successfully in {} ms (format: {}, size: {} bytes)",
                    durationMs, format, imageBytes.length);

            return FingerprintDataDto.builder()
                    .fingerprintDataUrl(dataUrl)
                    .imageBase64(base64Image)
                    .textFir(textFir)
                    .imageWidth(DEFAULT_WIDTH)
                    .imageHeight(DEFAULT_HEIGHT)
                    .imageSizeBytes(imageBytes.length)
                    .imageFormat(format.toLowerCase())
                    .savedFilePath(savedFilePath)
                    .durationMs(durationMs)
                    .captureTime(LocalDateTime.now())
                    .build();

        } catch (IOException e) {
            log.error("[MOCK] Error generating mock fingerprint image: {}", e.getMessage(), e);
            throw new HamsterScannerException("Failed to generate mock fingerprint image: " + e.getMessage(), 500, HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    public byte[] captureFingerprintRawImage(FingerprintCaptureRequest request) {
        FingerprintDataDto dto = captureFingerprint(request);
        return Base64.getDecoder().decode(dto.getImageBase64());
    }

    @Override
    public FingerprintVerifyResponse verifyMatch(FingerprintVerifyRequest request) {
        log.info("[MOCK] Simulating fingerprint verification request");
        long startTime = System.currentTimeMillis();

        if (request == null || request.getTemplate1() == null || request.getTemplate1().trim().isEmpty()) {
            throw new HamsterScannerException("template1 (FIR string) is required for verification.", 400, HttpStatus.BAD_REQUEST);
        }

        int delay = properties.getMockDelayMs() > 0 ? (properties.getMockDelayMs() / 2) : 250;
        simulateDelay(delay);

        long durationMs = System.currentTimeMillis() - startTime;

        // Scenario A: 1:1 matching of two templates
        if (request.getTemplate2() != null && !request.getTemplate2().trim().isEmpty()) {
            String t1 = request.getTemplate1().trim();
            String t2 = request.getTemplate2().trim();

            boolean isMismatch = t2.equalsIgnoreCase("MISMATCH") || t2.equalsIgnoreCase("FAIL") || t2.equalsIgnoreCase("NO_MATCH");
            boolean matched = !isMismatch;

            return FingerprintVerifyResponse.builder()
                    .matched(matched)
                    .details(matched ? "Mock: Fingerprint templates matched successfully" : "Mock: Fingerprint templates did not match")
                    .durationMs(durationMs)
                    .build();
        } else {
            // Scenario B: Live finger match against template1
            return FingerprintVerifyResponse.builder()
                    .matched(true)
                    .details("Mock: Live finger verified and matched with template")
                    .durationMs(durationMs)
                    .build();
        }
    }

    @Override
    public DeviceInfoResponse getDeviceInfo() {
        log.info("[MOCK] Returning mock device diagnostic info");
        return DeviceInfoResponse.builder()
                .connected(true)
                .deviceCount(1)
                .openedDeviceId(255)
                .deviceName("Nitgen Hamster I/II/III [MOCK DEV MODE]")
                .description("Simulated Nitgen Hamster Optical Biometric Scanner for Development & Testing")
                .sdkVersion("NBioBSP SDK v4.8 (Mock Engine)")
                .imageWidth(DEFAULT_WIDTH)
                .imageHeight(DEFAULT_HEIGHT)
                .brightness(50)
                .contrast(50)
                .gain(50)
                .detectedDevices(Arrays.asList("Nitgen eNBioScan-C1 / Hamster USB (Mock Hardware Device 255)"))
                .build();
    }

    @Override
    public boolean pingDevice() {
        log.debug("[MOCK] Ping device check - returning true");
        return true;
    }

    /**
     * Loads a random fingerprint image from the classpath {@code /images} folder.
     * Falls back to a synthetic graphic if no images are available.
     */
    private BufferedImage generateMockFingerprintImage(int width, int height) {
        try {
            Resource[] resources = resourceResolver.getResources(IMAGE_RESOURCE_PATH);
            if (resources.length > 0) {
                Resource resource = resources[RANDOM.nextInt(resources.length)];
                try (InputStream is = resource.getInputStream()) {
                    BufferedImage source = ImageIO.read(is);
                    if (source != null) {
                        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
                        Graphics2D g2d = image.createGraphics();
                        try {
                            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                            g2d.drawImage(source, 0, 0, width, height, null);
                        } finally {
                            g2d.dispose();
                        }
                        log.info("[MOCK] Loaded random fingerprint image from resources: {}", resource.getFilename());
                        return image;
                    }
                }
            }
            log.warn("[MOCK] No fingerprint images found at {}, falling back to synthetic image", IMAGE_RESOURCE_PATH);
        } catch (IOException e) {
            log.warn("[MOCK] Failed to load fingerprint image from resources, falling back to synthetic image: {}",
                    e.getMessage());
        }

        return generateSyntheticFingerprintImage(width, height);
    }

    /**
     * Generates a realistic synthetic fingerprint graphic with concentric oval loops and ridges.
     */
    private BufferedImage generateSyntheticFingerprintImage(int width, int height) {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2d = image.createGraphics();

        try {
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

            // Light / white background typical of optical sensors
            g2d.setColor(new Color(245, 245, 245));
            g2d.fillRect(0, 0, width, height);

            int centerX = width / 2;
            int centerY = height / 2 - 10;

            // Draw concentric elliptical friction ridges
            int maxRadiusX = (int) (width * 0.42);
            int maxRadiusY = (int) (height * 0.45);
            int ridgeStep = 6;

            for (int r = 10; r < Math.max(maxRadiusX, maxRadiusY); r += ridgeStep) {
                int rx = (int) (r * 0.82);
                int ry = (int) (r * 1.12);

                // Ridge color variation (dark gray to charcoal)
                int shade = 35 + (r % 25);
                g2d.setColor(new Color(shade, shade, shade));
                g2d.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

                // Draw upper fingerprint core loops
                g2d.draw(new Ellipse2D.Double(centerX - rx, centerY - ry, rx * 2, ry * 2));
            }

            // Draw fingerprint core whorl center
            g2d.setColor(new Color(30, 30, 30));
            g2d.fill(new Ellipse2D.Double(centerX - 4, centerY - 6, 8, 12));

            // Add bottom delta branching lines
            g2d.setStroke(new BasicStroke(2.0f));
            for (int i = 0; i < 6; i++) {
                int yOffset = centerY + 40 + (i * 12);
                g2d.drawLine(centerX - 70 - (i * 5), yOffset, centerX + 70 + (i * 5), yOffset + 15);
            }

            // Outer sensor boundary vignette
            g2d.setColor(new Color(210, 210, 210));
            g2d.setStroke(new BasicStroke(1.0f));
            g2d.drawRect(2, 2, width - 4, height - 4);

        } finally {
            g2d.dispose();
        }

        return image;
    }

    private String generateMockTextFir() {
        String randomHex = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        return MOCK_FIR_PREFIX + randomHex + "A1B2C3D4E5F67890" + randomHex;
    }

    private void simulateDelay(int millis) {
        if (millis > 0) {
            try {
                Thread.sleep(millis);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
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
                    : "mock_fingerprint_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmssSSS")) + "." + ext;

            File targetFile = new File(dirPath, filename);
            try (FileOutputStream fos = new FileOutputStream(targetFile)) {
                fos.write(imageBytes);
                fos.flush();
            }
            log.info("[MOCK] Saved mock fingerprint image to disk: {}", targetFile.getAbsolutePath());
            return targetFile.getAbsolutePath();
        } catch (IOException e) {
            log.error("[MOCK] Failed to save mock fingerprint image to disk: {}", e.getMessage(), e);
            return null;
        }
    }
}
