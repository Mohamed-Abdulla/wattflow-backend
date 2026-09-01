package com.wattflow.device_service.security;

import com.wattflow.device_service.entity.Device;
import com.wattflow.device_service.grpc.UserGrpcClient;
import com.wattflow.device_service.repository.DeviceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component("deviceSecurity")
public class DeviceSecurity {
    private final DeviceRepository devices;
    private final UserGrpcClient users;

    public DeviceSecurity(DeviceRepository devices, UserGrpcClient users) {
        this.devices = devices;
        this.users = users;
    }

    public boolean isOwner(Long deviceId, Authentication authentication) {
        if (deviceId == null || authentication == null) return false;
        Device device = devices.findById(deviceId).orElse(null);
        Long userId = users.findUserIdByIdentitySubject(authentication.getName());
        return device != null && userId != null && userId.equals(device.getUserId());
    }

    public boolean canAccessUser(Long userId, Authentication authentication) {
        if (userId == null || authentication == null) return false;
        Long currentUserId = users.findUserIdByIdentitySubject(authentication.getName());
        return currentUserId != null && currentUserId.equals(userId);
    }

    public boolean canCreateForUser(Long userId, Authentication authentication) {
        return authentication != null && (authentication.getAuthorities().stream().anyMatch(a -> Objects.equals(a.getAuthority(), "ROLE_ADMIN")) || canAccessUser(userId, authentication));
    }
}
