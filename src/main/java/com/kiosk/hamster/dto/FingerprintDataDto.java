package com.kiosk.hamster.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Fingerprint capture result containing image data, Base64 data URL, and biometric FIR template")
public class FingerprintDataDto {

    @Schema(description = "Base64 HTML Data URL for direct UI rendering (e.g. in HTML <img src='...'>)",
            example = "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAA...")
    private String fingerprintDataUrl;

    @Schema(description = "Raw Base64 string of the captured fingerprint image",
            example = "iVBORw0KGgoAAAANSUhEUgAA...")
    private String imageBase64;

    @Schema(description = "Biometric Text FIR (Fingerprint Information Record) template string for storage or matching",
            example = "4E495447454E000001000000...")
    private String textFir;

    @Schema(description = "Width of the captured fingerprint image in pixels", example = "260")
    private Integer imageWidth;

    @Schema(description = "Height of the captured fingerprint image in pixels", example = "300")
    private Integer imageHeight;

    @Schema(description = "Image file size in bytes", example = "18450")
    private Integer imageSizeBytes;

    @Schema(description = "Image format (e.g. 'png', 'jpg', 'bmp')", example = "png")
    private String imageFormat;

    @Schema(description = "Absolute path where the image file was saved on the server, if saveToDisk was true",
            example = "C:/temp/fingerprints/finger_20260803_120000.png")
    private String savedFilePath;

    @Schema(description = "Total elapsed time in milliseconds for the capture operation", example = "1250")
    private Long durationMs;

    @Schema(description = "Timestamp when the fingerprint was captured", example = "2026-08-03T12:00:00")
    private LocalDateTime captureTime;

    public FingerprintDataDto() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final FingerprintDataDto dto = new FingerprintDataDto();

        public Builder fingerprintDataUrl(String fingerprintDataUrl) {
            dto.setFingerprintDataUrl(fingerprintDataUrl);
            return this;
        }

        public Builder imageBase64(String imageBase64) {
            dto.setImageBase64(imageBase64);
            return this;
        }

        public Builder textFir(String textFir) {
            dto.setTextFir(textFir);
            return this;
        }

        public Builder imageWidth(Integer imageWidth) {
            dto.setImageWidth(imageWidth);
            return this;
        }

        public Builder imageHeight(Integer imageHeight) {
            dto.setImageHeight(imageHeight);
            return this;
        }

        public Builder imageSizeBytes(Integer imageSizeBytes) {
            dto.setImageSizeBytes(imageSizeBytes);
            return this;
        }

        public Builder imageFormat(String imageFormat) {
            dto.setImageFormat(imageFormat);
            return this;
        }

        public Builder savedFilePath(String savedFilePath) {
            dto.setSavedFilePath(savedFilePath);
            return this;
        }

        public Builder durationMs(Long durationMs) {
            dto.setDurationMs(durationMs);
            return this;
        }

        public Builder captureTime(LocalDateTime captureTime) {
            dto.setCaptureTime(captureTime);
            return this;
        }

        public FingerprintDataDto build() {
            return dto;
        }
    }

    public String getFingerprintDataUrl() {
        return fingerprintDataUrl;
    }

    public void setFingerprintDataUrl(String fingerprintDataUrl) {
        this.fingerprintDataUrl = fingerprintDataUrl;
    }

    public String getImageBase64() {
        return imageBase64;
    }

    public void setImageBase64(String imageBase64) {
        this.imageBase64 = imageBase64;
    }

    public String getTextFir() {
        return textFir;
    }

    public void setTextFir(String textFir) {
        this.textFir = textFir;
    }

    public Integer getImageWidth() {
        return imageWidth;
    }

    public void setImageWidth(Integer imageWidth) {
        this.imageWidth = imageWidth;
    }

    public Integer getImageHeight() {
        return imageHeight;
    }

    public void setImageHeight(Integer imageHeight) {
        this.imageHeight = imageHeight;
    }

    public Integer getImageSizeBytes() {
        return imageSizeBytes;
    }

    public void setImageSizeBytes(Integer imageSizeBytes) {
        this.imageSizeBytes = imageSizeBytes;
    }

    public String getImageFormat() {
        return imageFormat;
    }

    public void setImageFormat(String imageFormat) {
        this.imageFormat = imageFormat;
    }

    public String getSavedFilePath() {
        return savedFilePath;
    }

    public void setSavedFilePath(String savedFilePath) {
        this.savedFilePath = savedFilePath;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }

    public LocalDateTime getCaptureTime() {
        return captureTime;
    }

    public void setCaptureTime(LocalDateTime captureTime) {
        this.captureTime = captureTime;
    }
}
