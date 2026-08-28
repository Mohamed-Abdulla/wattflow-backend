package com.home_energy_tracker.usage_service.api;

import com.home_energy_tracker.usage_service.dto.UsageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Tag(name = "Usage Metrics", description = "APIs for querying historical smart home energy telemetry metrics")
@RequestMapping("/api/v1/usage")
public interface UsageApi {

    @Operation(summary = "Get historical energy usage by device ID", description = "Retrieves timeseries energy consumption records stored in InfluxDB for a specific device and time range")
    @ApiResponse(responseCode = "200", description = "Telemetry history successfully retrieved")
    @ApiResponse(responseCode = "400", description = "Invalid request parameters")
    @GetMapping("/device/{deviceId}")
    List<UsageResponse> getDeviceUsageHistory(
            @PathVariable("deviceId") Long deviceId,
            @RequestParam(value = "range", required = false, defaultValue = "24h") String range
    );
}
