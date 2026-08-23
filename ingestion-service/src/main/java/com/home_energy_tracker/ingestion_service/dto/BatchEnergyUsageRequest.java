package com.home_energy_tracker.ingestion_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record BatchEnergyUsageRequest(
    @NotEmpty(message = "Telemetry list cannot be empty")
    List<@Valid EnergyUsageDto> telemetry
) {}
