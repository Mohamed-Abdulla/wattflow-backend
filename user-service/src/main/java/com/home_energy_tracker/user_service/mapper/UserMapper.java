package com.home_energy_tracker.user_service.mapper;

import com.home_energy_tracker.user_service.dto.UserCreateRequest;
import com.home_energy_tracker.user_service.dto.UserResponse;
import com.home_energy_tracker.user_service.dto.UserUpdateRequest;
import com.home_energy_tracker.user_service.entity.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public User toEntity(UserCreateRequest request) {
        if (request == null) {
            return null;
        }
        return User.builder()
                .name(request.name())
                .surname(request.surname())
                .email(request.email())
                .address(request.address())
                .alerting(request.alerting())
                .energyAlertingThreshold(request.energyAlertingThreshold())
                .build();
    }

    public UserResponse toResponse(User entity) {
        if (entity == null) {
            return null;
        }
        return UserResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .surname(entity.getSurname())
                .email(entity.getEmail())
                .address(entity.getAddress())
                .alerting(entity.isAlerting())
                .energyAlertingThreshold(entity.getEnergyAlertingThreshold())
                .build();
    }

    public void updateEntity(UserUpdateRequest request, User entity) {
        if (request == null || entity == null) {
            return;
        }
        entity.setName(request.name());
        entity.setSurname(request.surname());
        entity.setEmail(request.email());
        entity.setAddress(request.address());
        entity.setAlerting(request.alerting());
        entity.setEnergyAlertingThreshold(request.energyAlertingThreshold());
    }
}
