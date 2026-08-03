package com.kiosk.hamster.service;

import com.kiosk.hamster.dto.DeviceInfoResponse;
import com.kiosk.hamster.dto.FingerprintCaptureRequest;
import com.kiosk.hamster.dto.FingerprintDataDto;
import com.kiosk.hamster.dto.FingerprintVerifyRequest;
import com.kiosk.hamster.dto.FingerprintVerifyResponse;

public interface HamsterScannerService {

    /**
     * Captures a fingerprint image and template from the Nitgen Hamster hardware scanner.
     *
     * @param request capture request containing timeout, format, quality, etc.
     * @return FingerprintDataDto containing image Base64, HTML data URL, and ANSI/ISO text FIR
     */
    FingerprintDataDto captureFingerprint(FingerprintCaptureRequest request);

    /**
     * Captures a fingerprint and directly returns the raw binary image bytes (e.g. PNG/JPEG).
     *
     * @param request capture request parameters
     * @return raw binary image byte array
     */
    byte[] captureFingerprintRawImage(FingerprintCaptureRequest request);

    /**
     * Compares two fingerprint templates (1:1 matching) or compares a template with a live finger.
     *
     * @param request verification request with template1 and template2
     * @return FingerprintVerifyResponse indicating match status
     */
    FingerprintVerifyResponse verifyMatch(FingerprintVerifyRequest request);

    /**
     * Queries connected Nitgen Hamster device info, driver status, resolution, and sensor settings.
     *
     * @return DeviceInfoResponse
     */
    DeviceInfoResponse getDeviceInfo();

    /**
     * Performs a lightweight check to verify if the Nitgen Hamster scanner is responsive.
     *
     * @return true if device is connected and functional, false otherwise
     */
    boolean pingDevice();
}
