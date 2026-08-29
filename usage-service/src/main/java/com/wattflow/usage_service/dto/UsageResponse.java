package com.wattflow.usage_service.dto;

import java.time.Instant;

public record UsageResponse(
        Long deviceId,
        Double energyConsumed,
        Instant timestamp
) {}
