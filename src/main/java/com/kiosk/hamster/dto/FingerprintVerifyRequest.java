package com.kiosk.hamster.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import javax.validation.constraints.NotBlank;

@Schema(description = "Request to verify 1:1 match between two fingerprint templates (FIR strings) or against a live finger")
public class FingerprintVerifyRequest {

    @NotBlank(message = "template1 is required")
    @Schema(description = "First TextFIR fingerprint template string to compare", required = true,
            example = "4E495447454E000001000000...")
    private String template1;

    @Schema(description = "Second TextFIR fingerprint template string to compare. If omitted, live finger capture will be triggered.",
            example = "4E495447454E000001000000...")
    private String template2;

    @Schema(description = "Capture timeout in seconds if verifying against live finger", example = "10")
    private Integer timeoutSeconds;

    @Schema(description = "Security level for matching (1 to 7, default: 5)", example = "5")
    private Integer securityLevel;

    public FingerprintVerifyRequest() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final FingerprintVerifyRequest req = new FingerprintVerifyRequest();

        public Builder template1(String template1) {
            req.setTemplate1(template1);
            return this;
        }

        public Builder template2(String template2) {
            req.setTemplate2(template2);
            return this;
        }

        public Builder timeoutSeconds(Integer timeoutSeconds) {
            req.setTimeoutSeconds(timeoutSeconds);
            return this;
        }

        public Builder securityLevel(Integer securityLevel) {
            req.setSecurityLevel(securityLevel);
            return this;
        }

        public FingerprintVerifyRequest build() {
            return req;
        }
    }

    public String getTemplate1() {
        return template1;
    }

    public void setTemplate1(String template1) {
        this.template1 = template1;
    }

    public String getTemplate2() {
        return template2;
    }

    public void setTemplate2(String template2) {
        this.template2 = template2;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Integer getSecurityLevel() {
        return securityLevel;
    }

    public void setSecurityLevel(Integer securityLevel) {
        this.securityLevel = securityLevel;
    }
}
