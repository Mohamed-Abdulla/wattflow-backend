package com.home_energy_tracker.ingestion_service.api;

import com.home_energy_tracker.ingestion_service.dto.BatchEnergyUsageRequest;
import com.home_energy_tracker.ingestion_service.dto.EnergyUsageDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

@Tag(name = "Ingestion Management", description = "APIs for ingesting real-time energy usage device data")
@RequestMapping("/api/v1/ingestion")
public interface IngestionApi {

    @Operation(summary = "Ingest energy usage telemetry", description = "Ingests energy consumption telemetry from a smart home IoT device and publishes it to the Kafka event queue")
    @ApiResponse(responseCode = "201", description = "Telemetry data successfully ingested")
    @ApiResponse(responseCode = "400", description = "Invalid request schema or validation failure")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void ingestData(@Valid @RequestBody EnergyUsageDto usageDto);

    @Operation(summary = "Ingest batch energy usage telemetry", description = "Ingests a batch of energy usage telemetry events from smart meters and publishes them to the Kafka event queue")
    @ApiResponse(responseCode = "202", description = "Telemetry batch accepted for processing")
    @ApiResponse(responseCode = "400", description = "Invalid request schema or validation failure")
    @PostMapping("/batch")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void ingestBatch(@Valid @RequestBody BatchEnergyUsageRequest batchRequest);
}
