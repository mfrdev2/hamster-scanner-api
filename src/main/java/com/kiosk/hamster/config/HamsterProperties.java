package com.kiosk.hamster.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "hamster.scanner")
public class HamsterProperties {

    private int timeoutMs = 10000;
    private int imageQuality = 100;
    private int windowStyle = 1;
    private String imageFormat = "png";
    private boolean saveToDisk = false;
    private String outputDir = "C:/temp/fingerprints";
    private String dllPath = "";
    private int deviceId = 255;
    private boolean mockEnabled = false;
    private int mockDelayMs = 500;

    public HamsterProperties() {
    }

    public int getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(int timeoutMs) {
        this.timeoutMs = timeoutMs;
    }

    public int getImageQuality() {
        return imageQuality;
    }

    public void setImageQuality(int imageQuality) {
        this.imageQuality = imageQuality;
    }

    public int getWindowStyle() {
        return windowStyle;
    }

    public void setWindowStyle(int windowStyle) {
        this.windowStyle = windowStyle;
    }

    public String getImageFormat() {
        return imageFormat;
    }

    public void setImageFormat(String imageFormat) {
        this.imageFormat = imageFormat;
    }

    public boolean isSaveToDisk() {
        return saveToDisk;
    }

    public void setSaveToDisk(boolean saveToDisk) {
        this.saveToDisk = saveToDisk;
    }

    public String getOutputDir() {
        return outputDir;
    }

    public void setOutputDir(String outputDir) {
        this.outputDir = outputDir;
    }

    public String getDllPath() {
        return dllPath;
    }

    public void setDllPath(String dllPath) {
        this.dllPath = dllPath;
    }

    public int getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(int deviceId) {
        this.deviceId = deviceId;
    }

    public boolean isMockEnabled() {
        return mockEnabled;
    }

    public void setMockEnabled(boolean mockEnabled) {
        this.mockEnabled = mockEnabled;
    }

    public int getMockDelayMs() {
        return mockDelayMs;
    }

    public void setMockDelayMs(int mockDelayMs) {
        this.mockDelayMs = mockDelayMs;
    }
}
