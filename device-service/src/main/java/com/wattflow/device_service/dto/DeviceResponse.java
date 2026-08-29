package com.wattflow.device_service.dto;

import com.wattflow.device_service.model.DeviceType;
import lombok.Builder;

@Builder
public record DeviceResponse(
        Long id,
        String name,
        DeviceType type,
        String location,
        Long userId
) {
}
