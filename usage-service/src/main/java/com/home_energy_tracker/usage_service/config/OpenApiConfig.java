package com.home_energy_tracker.usage_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI usageOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Usage Service API")
                        .description("REST API for querying historical smart home energy telemetry metrics stored in InfluxDB")
                        .version("1.0.0"));
    }
}
