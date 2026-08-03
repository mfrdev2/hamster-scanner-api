package com.kiosk.hamster.controller;

import com.kiosk.hamster.dto.ApiResponse;
import com.kiosk.hamster.dto.DeviceInfoResponse;
import com.kiosk.hamster.dto.FingerprintCaptureRequest;
import com.kiosk.hamster.dto.FingerprintDataDto;
import com.kiosk.hamster.dto.FingerprintVerifyRequest;
import com.kiosk.hamster.dto.FingerprintVerifyResponse;
import com.kiosk.hamster.service.HamsterScannerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@CrossOrigin(originPatterns = "*")
@Tag(name = "Hamster Fingerprint Scanner API", description = "REST endpoints for Nitgen Hamster biometric fingerprint scanner hardware")
public class HamsterScannerController {

    private static final Logger log = LoggerFactory.getLogger(HamsterScannerController.class);
    private final HamsterScannerService hamsterScannerService;

    public HamsterScannerController(HamsterScannerService hamsterScannerService) {
        this.hamsterScannerService = hamsterScannerService;
    }

    /**
     * Primary REST endpoint to capture fingerprint from Nitgen Hamster scanner (POST).
     */
    @PostMapping(
            value = "/api/capture-fingerprint",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Capture Fingerprint (POST)",
            description = "Triggers the Nitgen Hamster optical fingerprint scanner, waits for finger placement, and returns the Base64 image along with ANSI/ISO biometric TextFIR template."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Fingerprint captured successfully",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "408", description = "Capture timed out or cancelled"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Scanner is currently in use by another request"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503", description = "Nitgen scanner device disconnected or unavailable")
    })
    public ResponseEntity<ApiResponse<FingerprintDataDto>> captureFingerprintPost(
            @RequestBody(required = false) FingerprintCaptureRequest request) {

        log.info("Received POST /api/capture-fingerprint request");
        FingerprintDataDto result = hamsterScannerService.captureFingerprint(request);
        return ResponseEntity.ok(ApiResponse.success(result, "Fingerprint captured successfully"));
    }

    /**
     * Alternative GET endpoint to capture fingerprint with query parameters.
     */
    @GetMapping(
            value = "/api/capture-fingerprint",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Capture Fingerprint (GET)",
            description = "GET variant for capturing fingerprint with query parameters."
    )
    public ResponseEntity<?> captureFingerprintGet(
            @Parameter(description = "Timeout in seconds (e.g. 10)", example = "10")
            @RequestParam(name = "timeoutSeconds", required = false) Integer timeoutSeconds,

            @Parameter(description = "Timeout in milliseconds (e.g. 10000)", example = "10000")
            @RequestParam(name = "timeoutMs", required = false) Integer timeoutMs,

            @Parameter(description = "Image format: 'png' (default), 'jpg', or 'bmp'", example = "png")
            @RequestParam(name = "format", required = false, defaultValue = "png") String format,

            @Parameter(description = "Response format: 'json' (default) or 'image' (returns raw image binary stream)", example = "json")
            @RequestParam(name = "responseType", required = false, defaultValue = "json") String responseType,

            @Parameter(description = "Image quality threshold (1-100)", example = "100")
            @RequestParam(name = "quality", required = false) Integer quality,

            @Parameter(description = "Window style: 1 = INVISIBLE (silent), 0 = POPUP (Nitgen UI dialog)", example = "1")
            @RequestParam(name = "windowStyle", required = false) Integer windowStyle,

            @Parameter(description = "Whether to save image on server disk", example = "false")
            @RequestParam(name = "saveToDisk", required = false) Boolean saveToDisk,

            @Parameter(description = "Custom filename if saving to disk", example = "fingerprint.png")
            @RequestParam(name = "filename", required = false) String filename) {

        FingerprintCaptureRequest request = FingerprintCaptureRequest.builder()
                .timeoutSeconds(timeoutSeconds)
                .timeoutMs(timeoutMs)
                .imageFormat(format)
                .quality(quality)
                .windowStyle(windowStyle)
                .saveToDisk(saveToDisk)
                .filename(filename)
                .build();

        if ("image".equalsIgnoreCase(responseType) || "binary".equalsIgnoreCase(responseType)) {
            byte[] imageBytes = hamsterScannerService.captureFingerprintRawImage(request);
            MediaType mediaType = "jpg".equalsIgnoreCase(format) || "jpeg".equalsIgnoreCase(format)
                    ? MediaType.IMAGE_JPEG
                    : MediaType.IMAGE_PNG;

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"fingerprint." + format + "\"")
                    .contentType(mediaType)
                    .body(imageBytes);
        }

        FingerprintDataDto result = hamsterScannerService.captureFingerprint(request);
        return ResponseEntity.ok(ApiResponse.success(result, "Fingerprint captured successfully"));
    }

    /**
     * Direct binary image stream endpoint for direct embedding in HTML <img> tags or browser viewing.
     */
    @GetMapping(
            value = "/api/capture-fingerprint/image",
            produces = {MediaType.IMAGE_PNG_VALUE, MediaType.IMAGE_JPEG_VALUE}
    )
    @Operation(
            summary = "Capture Fingerprint Image Stream",
            description = "Captures fingerprint and streams raw PNG/JPEG binary image directly with Content-Type header."
    )
    public ResponseEntity<byte[]> captureFingerprintImage(
            @RequestParam(name = "timeoutSeconds", required = false) Integer timeoutSeconds,
            @RequestParam(name = "format", required = false, defaultValue = "png") String format) {

        FingerprintCaptureRequest request = FingerprintCaptureRequest.builder()
                .timeoutSeconds(timeoutSeconds)
                .imageFormat(format)
                .build();

        byte[] imageBytes = hamsterScannerService.captureFingerprintRawImage(request);
        MediaType mediaType = "jpg".equalsIgnoreCase(format) || "jpeg".equalsIgnoreCase(format)
                ? MediaType.IMAGE_JPEG
                : MediaType.IMAGE_PNG;

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"fingerprint." + format + "\"")
                .contentType(mediaType)
                .body(imageBytes);
    }

    /**
     * Biometric 1:1 Matching / Verification endpoint.
     */
    @PostMapping(
            value = "/api/fingerprint/verify",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Verify Fingerprint (1:1 Matching)",
            description = "Performs 1:1 biometric comparison between two TextFIR templates or compares template1 with a freshly placed live finger."
    )
    public ResponseEntity<ApiResponse<FingerprintVerifyResponse>> verifyFingerprint(
            @Valid @RequestBody FingerprintVerifyRequest request) {

        log.info("Received POST /api/fingerprint/verify request");
        FingerprintVerifyResponse result = hamsterScannerService.verifyMatch(request);
        return ResponseEntity.ok(ApiResponse.success(result, result.getDetails()));
    }

    /**
     * Query connected device info, model, resolution, and driver version.
     */
    @GetMapping(
            value = "/api/fingerprint/device-info",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Get Device Info",
            description = "Returns hardware status, model name, driver/SDK version, brightness, contrast, and gain settings."
    )
    public ResponseEntity<ApiResponse<DeviceInfoResponse>> getDeviceInfo() {
        DeviceInfoResponse info = hamsterScannerService.getDeviceInfo();
        return ResponseEntity.ok(ApiResponse.success(info, "Device info retrieved"));
    }

    /**
     * Hardware connectivity ping endpoint.
     */
    @GetMapping(
            value = "/api/fingerprint/ping",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Ping Device",
            description = "Checks whether the Nitgen Hamster hardware scanner is connected and operational."
    )
    public ResponseEntity<ApiResponse<Boolean>> pingDevice() {
        boolean connected = hamsterScannerService.pingDevice();
        return ResponseEntity.ok(ApiResponse.success(connected, connected ? "Device is connected and ready" : "Device not responsive"));
    }
}
