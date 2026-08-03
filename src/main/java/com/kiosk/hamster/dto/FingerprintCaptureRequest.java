package com.kiosk.hamster.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Request parameters for capturing a fingerprint")
public class FingerprintCaptureRequest {

    @Schema(description = "Capture timeout in seconds (e.g. 10). If provided, takes precedence over timeoutMs.", example = "10")
    private Integer timeoutSeconds;

    @Schema(description = "Capture timeout in milliseconds (e.g. 10000).", example = "10000")
    private Integer timeoutMs;

    @Schema(description = "Image format for output: 'png', 'jpg', or 'bmp' (default: 'png')", example = "png")
    private String imageFormat;

    @Schema(description = "Fingerprint image quality threshold (1-100, default: 100)", example = "100")
    private Integer quality;

    @Schema(description = "Window display style: 1 = INVISIBLE (headless/silent), 0 = POPUP (Nitgen visual UI dialog)", example = "1")
    private Integer windowStyle;

    @Schema(description = "Capture purpose: 1 = VERIFY (default), 2 = IDENTIFY, 3 = ENROLL, 6 = AUDIT", example = "1")
    private Integer purpose;

    @Schema(description = "Whether to save the captured fingerprint image to the server disk", example = "false")
    private Boolean saveToDisk;

    @Schema(description = "Custom filename to save as on disk (e.g. 'finger_user123.png')", example = "finger_sample.png")
    private String filename;

    public FingerprintCaptureRequest() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final FingerprintCaptureRequest req = new FingerprintCaptureRequest();

        public Builder timeoutSeconds(Integer timeoutSeconds) {
            req.setTimeoutSeconds(timeoutSeconds);
            return this;
        }

        public Builder timeoutMs(Integer timeoutMs) {
            req.setTimeoutMs(timeoutMs);
            return this;
        }

        public Builder imageFormat(String imageFormat) {
            req.setImageFormat(imageFormat);
            return this;
        }

        public Builder quality(Integer quality) {
            req.setQuality(quality);
            return this;
        }

        public Builder windowStyle(Integer windowStyle) {
            req.setWindowStyle(windowStyle);
            return this;
        }

        public Builder purpose(Integer purpose) {
            req.setPurpose(purpose);
            return this;
        }

        public Builder saveToDisk(Boolean saveToDisk) {
            req.setSaveToDisk(saveToDisk);
            return this;
        }

        public Builder filename(String filename) {
            req.setFilename(filename);
            return this;
        }

        public FingerprintCaptureRequest build() {
            return req;
        }
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public String getImageFormat() {
        return imageFormat;
    }

    public void setImageFormat(String imageFormat) {
        this.imageFormat = imageFormat;
    }

    public Integer getQuality() {
        return quality;
    }

    public void setQuality(Integer quality) {
        this.quality = quality;
    }

    public Integer getWindowStyle() {
        return windowStyle;
    }

    public void setWindowStyle(Integer windowStyle) {
        this.windowStyle = windowStyle;
    }

    public Integer getPurpose() {
        return purpose;
    }

    public void setPurpose(Integer purpose) {
        this.purpose = purpose;
    }

    public Boolean getSaveToDisk() {
        return saveToDisk;
    }

    public void setSaveToDisk(Boolean saveToDisk) {
        this.saveToDisk = saveToDisk;
    }

    public String getFilename() {
        return filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }
}
