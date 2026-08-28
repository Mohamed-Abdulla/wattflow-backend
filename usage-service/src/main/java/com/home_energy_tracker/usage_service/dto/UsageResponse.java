package com.home_energy_tracker.usage_service.dto;

import java.time.Instant;

public record UsageResponse(
        Long deviceId,
        Double energyConsumed,
        Instant timestamp
) {}
