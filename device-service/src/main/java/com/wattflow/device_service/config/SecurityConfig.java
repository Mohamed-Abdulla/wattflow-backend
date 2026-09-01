package com.wattflow.device_service.config;

import com.wattflow.security.ResourceServerSecurityConfig;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration
@Import(ResourceServerSecurityConfig.class)
public class SecurityConfig {
}
