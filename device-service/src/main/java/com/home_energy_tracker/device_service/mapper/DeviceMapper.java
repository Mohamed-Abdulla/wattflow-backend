package com.home_energy_tracker.device_service.mapper;

import com.home_energy_tracker.device_service.dto.DeviceCreateRequest;
import com.home_energy_tracker.device_service.dto.DeviceResponse;
import com.home_energy_tracker.device_service.dto.DeviceUpdateRequest;
import com.home_energy_tracker.device_service.entity.Device;
import org.springframework.stereotype.Component;

@Component
public class DeviceMapper {

    public Device toEntity(DeviceCreateRequest request) {
        if (request == null) {
            return null;
        }
        return Device.builder()
                .name(request.name())
                .type(request.type())
                .location(request.location())
                .userId(request.userId())
                .build();
    }

    public DeviceResponse toResponse(Device entity) {
        if (entity == null) {
            return null;
        }
        return DeviceResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .type(entity.getType())
                .location(entity.getLocation())
                .userId(entity.getUserId())
                .build();
    }

    public void updateEntity(DeviceUpdateRequest request, Device entity) {
        if (request == null || entity == null) {
            return;
        }
        entity.setName(request.name());
        entity.setType(request.type());
        entity.setLocation(request.location());
        entity.setUserId(request.userId());
    }
}
