package com.home_energy_tracker.ingestion_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ingestionOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Ingestion Service API")
                        .description("REST API for ingesting smart energy device usage telemetry events and publishing them to Kafka")
                        .version("1.0.0"));
    }
}
