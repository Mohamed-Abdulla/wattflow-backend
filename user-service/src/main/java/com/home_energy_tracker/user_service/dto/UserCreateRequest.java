package com.home_energy_tracker.user_service.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Builder;

@Builder
public record UserCreateRequest(
        @NotBlank(message = "Name is required")
        String name,

        String surname,

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email,

        String address,

        boolean alerting,

        @PositiveOrZero(message = "Energy alerting threshold must be zero or positive")
        double energyAlertingThreshold
) {
}
