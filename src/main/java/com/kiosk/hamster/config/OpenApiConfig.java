package com.kiosk.hamster.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

import java.util.Collections;

@Configuration
public class OpenApiConfig {
    private static final Logger log = LoggerFactory.getLogger(OpenApiConfig.class);

    @Value("${server.port:8079}")
    private String serverPort;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Value("${springdoc.swagger-ui.path:/swagger-ui.html}")
    private String swaggerUiPath;

    @Value("${springdoc.api-docs.path:/v3/api-docs}")
    private String apiDocsPath;

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .servers(Collections.singletonList(
                        new Server().url("http://localhost:" + serverPort).description("Local Kiosk Server")
                ))
                .info(new Info()
                        .title("Hamster Fingerprint Scanner REST API")
                        .version("1.0.0")
                        .description("High-performance Spring Boot REST microservice for interacting with Nitgen Hamster biometric optical fingerprint scanners (Hamster I/II/III/DX, eNBioScan-C1) via NBioBSP JNI SDK.\n\n"
                                + "Provides real-time fingerprint capture, Base64/PNG/JPEG/BMP image streaming, ANSI/ISO FIR templates, 1:1 biometric matching, and device diagnostic endpoints.")
                        .contact(new Contact()
                                .name("Kiosk Engineering Team")
                                .email("support@kiosk-app.local"))
                        .license(new License()
                                .name("Proprietary")
                                .url("https://nitgen.com")));
    }

    @EventListener(ApplicationReadyEvent.class)
    public void printSwaggerUrl() {
        String baseContext = (contextPath == null || contextPath.trim().isEmpty() || "/".equals(contextPath.trim()))
                ? ""
                : contextPath.trim();
        String swaggerUrl = "http://localhost:" + serverPort + baseContext + swaggerUiPath;
        String apiDocsUrl = "http://localhost:" + serverPort + baseContext + apiDocsPath;

        log.info("--------------------------------------------------------------------------------");
        log.info("Swagger UI documentation available at: {}", swaggerUrl);
        log.info("OpenAPI JSON documentation available at: {}", apiDocsUrl);
        log.info("--------------------------------------------------------------------------------");
    }
}
