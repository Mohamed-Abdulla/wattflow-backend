package com.wattflow.device_service.controller;

import com.wattflow.device_service.api.DeviceApi;
import com.wattflow.device_service.dto.DeviceCreateRequest;
import com.wattflow.device_service.dto.DeviceResponse;
import com.wattflow.device_service.dto.DeviceUpdateRequest;
import com.wattflow.device_service.service.DeviceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DeviceController implements DeviceApi {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:write') and @deviceSecurity.canCreateForUser(#p0.userId, authentication)")
    public ResponseEntity<DeviceResponse> createDevice(DeviceCreateRequest request) {
        DeviceResponse response = deviceService.createDevice(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:read') and hasAnyRole('USER', 'ADMIN', 'DEVELOPER')")
    public ResponseEntity<DeviceResponse> getDeviceById(Long id) {
        DeviceResponse response = deviceService.getDeviceById(id);
        return ResponseEntity.ok(response);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:read') and hasRole('ADMIN')")
    public ResponseEntity<List<DeviceResponse>> getAllDevices() {
        List<DeviceResponse> response = deviceService.getAllDevices();
        return ResponseEntity.ok(response);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:read') and hasAnyRole('USER', 'ADMIN', 'DEVELOPER')")
    public ResponseEntity<List<DeviceResponse>> getDevicesByUserId(Long userId) {
        List<DeviceResponse> response = deviceService.getDevicesByUserId(userId);
        return ResponseEntity.ok(response);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:write') and (hasRole('ADMIN') or (@deviceSecurity.isOwner(#p0, authentication) and @deviceSecurity.canCreateForUser(#p1.userId, authentication)))")
    public ResponseEntity<DeviceResponse> updateDevice(Long id, DeviceUpdateRequest request) {
        DeviceResponse response = deviceService.updateDevice(id, request);
        return ResponseEntity.ok(response);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_device:write') and (hasRole('ADMIN') or @deviceSecurity.isOwner(#p0, authentication))")
    public ResponseEntity<Void> deleteDevice(Long id) {
        deviceService.deleteDevice(id);
        return ResponseEntity.noContent().build();
    }
}
