package com.home_energy_tracker.device_service.controller;

import com.home_energy_tracker.device_service.api.DeviceApi;
import com.home_energy_tracker.device_service.dto.DeviceCreateRequest;
import com.home_energy_tracker.device_service.dto.DeviceResponse;
import com.home_energy_tracker.device_service.dto.DeviceUpdateRequest;
import com.home_energy_tracker.device_service.service.DeviceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DeviceController implements DeviceApi {

    private final DeviceService deviceService;

    public DeviceController(DeviceService deviceService) {
        this.deviceService = deviceService;
    }

    @Override
    public ResponseEntity<DeviceResponse> createDevice(DeviceCreateRequest request) {
        DeviceResponse response = deviceService.createDevice(request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @Override
    public ResponseEntity<DeviceResponse> getDeviceById(Long id) {
        DeviceResponse response = deviceService.getDeviceById(id);
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<List<DeviceResponse>> getAllDevices() {
        List<DeviceResponse> response = deviceService.getAllDevices();
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<List<DeviceResponse>> getDevicesByUserId(Long userId) {
        List<DeviceResponse> response = deviceService.getDevicesByUserId(userId);
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<DeviceResponse> updateDevice(Long id, DeviceUpdateRequest request) {
        DeviceResponse response = deviceService.updateDevice(id, request);
        return ResponseEntity.ok(response);
    }

    @Override
    public ResponseEntity<Void> deleteDevice(Long id) {
        deviceService.deleteDevice(id);
        return ResponseEntity.noContent().build();
    }
}
