package com.home_energy_tracker.device_service.service;

import com.home_energy_tracker.device_service.dto.DeviceCreateRequest;
import com.home_energy_tracker.device_service.dto.DeviceResponse;
import com.home_energy_tracker.device_service.dto.DeviceUpdateRequest;
import com.home_energy_tracker.device_service.entity.Device;
import com.home_energy_tracker.device_service.exception.ResourceNotFoundException;
import com.home_energy_tracker.device_service.exception.UserNotFoundException;
import com.home_energy_tracker.device_service.grpc.UserGrpcClient;
import com.home_energy_tracker.device_service.mapper.DeviceMapper;
import com.home_energy_tracker.device_service.repository.DeviceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final DeviceMapper deviceMapper;
    private final UserGrpcClient userGrpcClient;

    public DeviceService(DeviceRepository deviceRepository, DeviceMapper deviceMapper, UserGrpcClient userGrpcClient) {
        this.deviceRepository = deviceRepository;
        this.deviceMapper = deviceMapper;
        this.userGrpcClient = userGrpcClient;
    }

    @Transactional
    public DeviceResponse createDevice(DeviceCreateRequest request) {
        // Validate user existence via gRPC call to user-service
        boolean userExists = userGrpcClient.verifyUserExists(request.userId());
        if (!userExists) {
            throw new UserNotFoundException("Cannot register device. User with ID '" + request.userId() + "' not found.");
        }

        Device device = deviceMapper.toEntity(request);
        Device saved = deviceRepository.save(device);
        return deviceMapper.toResponse(saved);
    }

    public DeviceResponse getDeviceById(Long id) {
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Device with ID '" + id + "' not found"));
        return deviceMapper.toResponse(device);
    }

    public List<DeviceResponse> getAllDevices() {
        return deviceRepository.findAll().stream()
                .map(deviceMapper::toResponse)
                .collect(Collectors.toList());
    }

    public List<DeviceResponse> getDevicesByUserId(Long userId) {
        return deviceRepository.findByUserId(userId).stream()
                .map(deviceMapper::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public DeviceResponse updateDevice(Long id, DeviceUpdateRequest request) {
        Device device = deviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Device with ID '" + id + "' not found"));

        // Validate user existence via gRPC if user ID changed or updated
        if (!device.getUserId().equals(request.userId())) {
            boolean userExists = userGrpcClient.verifyUserExists(request.userId());
            if (!userExists) {
                throw new UserNotFoundException("Cannot update device. User with ID '" + request.userId() + "' not found.");
            }
        }

        deviceMapper.updateEntity(request, device);
        Device updated = deviceRepository.save(device);
        return deviceMapper.toResponse(updated);
    }

    @Transactional
    public void deleteDevice(Long id) {
        if (!deviceRepository.existsById(id)) {
            throw new ResourceNotFoundException("Device with ID '" + id + "' not found");
        }
        deviceRepository.deleteById(id);
    }
}
