package com.home_energy_tracker.usage_service.controller;

import com.home_energy_tracker.usage_service.api.UsageApi;
import com.home_energy_tracker.usage_service.dto.UsageResponse;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.query.FluxRecord;
import com.influxdb.query.FluxTable;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RestController
public class UsageController implements UsageApi {

    private final InfluxDBClient influxDBClient;

    @Value("${influxdb.bucket}")
    private String bucket;k

    @Value("${influxdb.org}")
    private String influxOrg;

    public UsageController(InfluxDBClient influxDBClient) {
        this.influxDBClient = influxDBClient;
    }

    @Override
    public List<UsageResponse> getDeviceUsageHistory(Long deviceId, String range) {
        String rangeParam = range;
        if (!rangeParam.startsWith("-")) {
            rangeParam = "-" + rangeParam;
        }

        // Validate range format to prevent Flux query injection
        if (!rangeParam.matches("^-\\d+[smhdwy]$")) {
            throw new IllegalArgumentException("Invalid range parameter format. Must be like '24h', '7d', '1h'.");
        }

        String query = String.format(
                "from(bucket: \"%s\") " +
                "  |> range(start: %s) " +
                "  |> filter(fn: (r) => r[\"_measurement\"] == \"energy_usage\" and r[\"deviceId\"] == \"%d\") " +
                "  |> filter(fn: (r) => r[\"_field\"] == \"energyConsumed\")",
                bucket, rangeParam, deviceId
        );

        List<UsageResponse> results = new ArrayList<>();
        List<FluxTable> tables = influxDBClient.getQueryApi().query(query, influxOrg);

        for (FluxTable table : tables) {
            for (FluxRecord record : table.getRecords()) {
                Double energy = record.getValue() != null ? Double.valueOf(record.getValue().toString()) : 0.0;
                Instant timestamp = record.getTime();
                results.add(new UsageResponse(deviceId, energy, timestamp));
            }
        }

        return results;
    }
}
