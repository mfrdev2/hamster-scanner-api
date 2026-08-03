package com.kiosk.hamster;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kiosk.hamster.dto.FingerprintCaptureRequest;
import com.kiosk.hamster.dto.FingerprintVerifyRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "hamster.scanner.mock-enabled=true",
        "hamster.scanner.mock-delay-ms=50"
})
public class MockHamsterScannerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void testPingDeviceInMockMode() throws Exception {
        mockMvc.perform(get("/api/fingerprint/ping"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data").value(true));
    }

    @Test
    void testDeviceInfoInMockMode() throws Exception {
        mockMvc.perform(get("/api/fingerprint/device-info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.connected").value(true))
                .andExpect(jsonPath("$.data.deviceName", containsString("MOCK")));
    }

    @Test
    void testCaptureFingerprintPostInMockMode() throws Exception {
        FingerprintCaptureRequest req = FingerprintCaptureRequest.builder()
                .imageFormat("png")
                .quality(100)
                .build();

        mockMvc.perform(post("/api/capture-fingerprint")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.imageBase64", not(emptyOrNullString())))
                .andExpect(jsonPath("$.data.fingerprintDataUrl", startsWith("data:image/png;base64,")))
                .andExpect(jsonPath("$.data.textFir", not(emptyOrNullString())))
                .andExpect(jsonPath("$.data.imageWidth").value(260))
                .andExpect(jsonPath("$.data.imageHeight").value(300));
    }

    @Test
    void testCaptureFingerprintImageStreamInMockMode() throws Exception {
        mockMvc.perform(get("/api/capture-fingerprint/image?format=png"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG_VALUE))
                .andExpect(header().string("Content-Disposition", containsString("fingerprint.png")));
    }

    @Test
    void testVerifyFingerprintInMockMode() throws Exception {
        FingerprintVerifyRequest req = FingerprintVerifyRequest.builder()
                .template1("4E495447454E00000100000000000104MOCK12345")
                .template2("4E495447454E00000100000000000104MOCK12345")
                .build();

        mockMvc.perform(post("/api/fingerprint/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.matched").value(true));
    }
}
