package com.home_energy_tracker.device_service.api;

import com.home_energy_tracker.device_service.dto.DeviceCreateRequest;
import com.home_energy_tracker.device_service.dto.DeviceResponse;
import com.home_energy_tracker.device_service.dto.DeviceUpdateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Device Management", description = "APIs for registering and tracking smart energy devices")
@RequestMapping("/api/v1/device")
public interface DeviceApi {

    @Operation(summary = "Register a new device", description = "Creates a new device in the system, verifying user existence internally via gRPC")
    @ApiResponse(responseCode = "201", description = "Device successfully registered")
    @ApiResponse(responseCode = "400", description = "Invalid request schema or gRPC validation failure")
    @PostMapping
    ResponseEntity<DeviceResponse> createDevice(@Valid @RequestBody DeviceCreateRequest request);

    @Operation(summary = "Get device details by ID")
    @ApiResponse(responseCode = "200", description = "Device found")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @GetMapping("/{id}")
    ResponseEntity<DeviceResponse> getDeviceById(@PathVariable Long id);

    @Operation(summary = "Get all registered devices")
    @ApiResponse(responseCode = "200", description = "All devices retrieved")
    @GetMapping
    ResponseEntity<List<DeviceResponse>> getAllDevices();

    @Operation(summary = "Get all devices belonging to a user")
    @ApiResponse(responseCode = "200", description = "Devices for the user retrieved")
    @GetMapping("/user/{userId}")
    ResponseEntity<List<DeviceResponse>> getDevicesByUserId(@PathVariable Long userId);

    @Operation(summary = "Update device details")
    @ApiResponse(responseCode = "200", description = "Device updated")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @PutMapping("/{id}")
    ResponseEntity<DeviceResponse> updateDevice(@PathVariable Long id, @Valid @RequestBody DeviceUpdateRequest request);

    @Operation(summary = "Delete device by ID")
    @ApiResponse(responseCode = "204", description = "Device deleted")
    @ApiResponse(responseCode = "404", description = "Device not found")
    @DeleteMapping("/{id}")
    ResponseEntity<Void> deleteDevice(@PathVariable Long id);
}
