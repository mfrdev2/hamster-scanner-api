package com.kiosk.hamster.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Nitgen Hamster device status and diagnostic information")
public class DeviceInfoResponse {

    @Schema(description = "Indicates whether the scanner device is physically connected and responsive", example = "true")
    private boolean connected;

    @Schema(description = "Total number of detected Nitgen fingerprint devices", example = "1")
    private int deviceCount;

    @Schema(description = "Current opened device ID (e.g. 0, 255 for Auto)", example = "0")
    private Integer openedDeviceId;

    @Schema(description = "Device hardware model name", example = "Nitgen eNBioScan-C1 / Hamster")
    private String deviceName;

    @Schema(description = "Device hardware description string", example = "Nitgen Biometric Fingerprint Device")
    private String description;

    @Schema(description = "Installed NBioBSP SDK / Driver version", example = "4.860")
    private String sdkVersion;

    @Schema(description = "Hardware sensor image width in pixels", example = "260")
    private Integer imageWidth;

    @Schema(description = "Hardware sensor image height in pixels", example = "300")
    private Integer imageHeight;

    @Schema(description = "Current hardware brightness setting", example = "50")
    private Integer brightness;

    @Schema(description = "Current hardware contrast setting", example = "50")
    private Integer contrast;

    @Schema(description = "Current hardware gain setting", example = "50")
    private Integer gain;

    @Schema(description = "List of all enumerated device names and instances")
    private List<String> detectedDevices;

    public DeviceInfoResponse() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final DeviceInfoResponse resp = new DeviceInfoResponse();

        public Builder connected(boolean connected) {
            resp.setConnected(connected);
            return this;
        }

        public Builder deviceCount(int deviceCount) {
            resp.setDeviceCount(deviceCount);
            return this;
        }

        public Builder openedDeviceId(Integer openedDeviceId) {
            resp.setOpenedDeviceId(openedDeviceId);
            return this;
        }

        public Builder deviceName(String deviceName) {
            resp.setDeviceName(deviceName);
            return this;
        }

        public Builder description(String description) {
            resp.setDescription(description);
            return this;
        }

        public Builder sdkVersion(String sdkVersion) {
            resp.setSdkVersion(sdkVersion);
            return this;
        }

        public Builder imageWidth(Integer imageWidth) {
            resp.setImageWidth(imageWidth);
            return this;
        }

        public Builder imageHeight(Integer imageHeight) {
            resp.setImageHeight(imageHeight);
            return this;
        }

        public Builder brightness(Integer brightness) {
            resp.setBrightness(brightness);
            return this;
        }

        public Builder contrast(Integer contrast) {
            resp.setContrast(contrast);
            return this;
        }

        public Builder gain(Integer gain) {
            resp.setGain(gain);
            return this;
        }

        public Builder detectedDevices(List<String> detectedDevices) {
            resp.setDetectedDevices(detectedDevices);
            return this;
        }

        public DeviceInfoResponse build() {
            return resp;
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public int getDeviceCount() {
        return deviceCount;
    }

    public void setDeviceCount(int deviceCount) {
        this.deviceCount = deviceCount;
    }

    public Integer getOpenedDeviceId() {
        return openedDeviceId;
    }

    public void setOpenedDeviceId(Integer openedDeviceId) {
        this.openedDeviceId = openedDeviceId;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public void setDeviceName(String deviceName) {
        this.deviceName = deviceName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getSdkVersion() {
        return sdkVersion;
    }

    public void setSdkVersion(String sdkVersion) {
        this.sdkVersion = sdkVersion;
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

    public Integer getBrightness() {
        return brightness;
    }

    public void setBrightness(Integer brightness) {
        this.brightness = brightness;
    }

    public Integer getContrast() {
        return contrast;
    }

    public void setContrast(Integer contrast) {
        this.contrast = contrast;
    }

    public Integer getGain() {
        return gain;
    }

    public void setGain(Integer gain) {
        this.gain = gain;
    }

    public List<String> getDetectedDevices() {
        return detectedDevices;
    }

    public void setDetectedDevices(List<String> detectedDevices) {
        this.detectedDevices = detectedDevices;
    }
}
