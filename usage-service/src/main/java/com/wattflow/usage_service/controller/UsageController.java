package com.wattflow.usage_service.controller;

import com.influxdb.client.InfluxDBClient;
import com.influxdb.query.FluxRecord;
import com.influxdb.query.FluxTable;
import com.wattflow.usage_service.api.UsageApi;
import com.wattflow.usage_service.dto.UsageResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
public class UsageController implements UsageApi {

    private final InfluxDBClient influxDBClient;

    @Value("${influxdb.bucket}")
    private String bucket;

    @Value("${influxdb.org}")
    private String influxOrg;

    public UsageController(InfluxDBClient influxDBClient) {
        this.influxDBClient = influxDBClient;
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_usage:read') and (hasRole('USER') or hasRole('ADMIN') or hasRole('DEVELOPER'))")
    public List<UsageResponse> getDeviceUsageHistory(Long deviceId, String range) {
        String query = getString(deviceId, range);

        List<UsageResponse> results = new ArrayList<>();
        List<FluxTable> tables = influxDBClient.getQueryApi().query(query, influxOrg);

        for (FluxTable table : tables) {
            for (FluxRecord record : table.getRecords()) {
                Double energy = record.getValue() != null ? Double.parseDouble(record.getValue().toString()) : 0.0;
                Instant timestamp = record.getTime();
                results.add(new UsageResponse(deviceId, energy, timestamp));
            }
        }

        return results;
    }

    private @NonNull String getString(Long deviceId, String range) {
        String rangeParam = range;
        if (!rangeParam.startsWith("-")) {
            rangeParam = "-" + rangeParam;
        }

        // Validate range format to prevent Flux query injection
        if (!rangeParam.matches("^-\\d+[smhdwy]$")) {
            throw new IllegalArgumentException("Invalid range parameter format. Must be like '24h', '7d', '1h'.");
        }

        return String.format(
                "from(bucket: \"%s\") " +
                "  |> range(start: %s) " +
                "  |> filter(fn: (r) => r[\"_measurement\"] == \"energy_usage\" and r[\"deviceId\"] == \"%d\") " +
                "  |> filter(fn: (r) => r[\"_field\"] == \"energyConsumed\")",
                bucket, rangeParam, deviceId
        );
    }
}
