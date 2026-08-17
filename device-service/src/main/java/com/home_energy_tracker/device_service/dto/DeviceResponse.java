package com.home_energy_tracker.device_service.dto;

import com.home_energy_tracker.device_service.model.DeviceType;
import lombok.Builder;

@Builder
public record DeviceResponse(
        Long id,
        String name,
        DeviceType type,
        String location,
        Long userId
) {}
