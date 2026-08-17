package com.home_energy_tracker.device_service.dto;

import com.home_energy_tracker.device_service.model.DeviceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;

@Builder
public record DeviceUpdateRequest(
        @NotBlank(message = "Device name is required")
        String name,

        @NotNull(message = "Device type is required")
        DeviceType type,

        String location,

        @NotNull(message = "User ID is required")
        Long userId
) {}
