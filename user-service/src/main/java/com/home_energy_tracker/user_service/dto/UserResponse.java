package com.home_energy_tracker.user_service.dto;

import lombok.Builder;

@Builder
public record UserResponse(
        Long id,
        String name,
        String surname,
        String email,
        String address,
        boolean alerting,
        double energyAlertingThreshold
) {
}
