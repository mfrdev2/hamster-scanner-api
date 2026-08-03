package com.kiosk.hamster.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Fingerprint 1:1 verification result")
public class FingerprintVerifyResponse {

    @Schema(description = "Indicates whether the fingerprints match", example = "true")
    private boolean matched;

    @Schema(description = "Verification details or score description", example = "Fingerprint verification matched successfully")
    private String details;

    @Schema(description = "Total verification time in milliseconds", example = "45")
    private Long durationMs;

    public FingerprintVerifyResponse() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private final FingerprintVerifyResponse resp = new FingerprintVerifyResponse();

        public Builder matched(boolean matched) {
            resp.setMatched(matched);
            return this;
        }

        public Builder details(String details) {
            resp.setDetails(details);
            return this;
        }

        public Builder durationMs(Long durationMs) {
            resp.setDurationMs(durationMs);
            return this;
        }

        public FingerprintVerifyResponse build() {
            return resp;
        }
    }

    public boolean isMatched() {
        return matched;
    }

    public void setMatched(boolean matched) {
        this.matched = matched;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(Long durationMs) {
        this.durationMs = durationMs;
    }
}
