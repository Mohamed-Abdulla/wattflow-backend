package com.home_energy_tracker.usage_service.consumer;

import com.home_energy_tracker.kafka.event.EnergyUsageEvent;
import com.influxdb.client.InfluxDBClient;
import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class UsageConsumer {

    private final InfluxDBClient influxDBClient;

    @Value("${influxdb.bucket}")
    private String bucket;

    @Value("${influxdb.org}")
    private String influxOrg;

    public UsageConsumer(InfluxDBClient influxDBClient) {
        this.influxDBClient = influxDBClient;
    }

    @KafkaListener(topics = "energy-usage", groupId = "usage-group")
    public void consume(EnergyUsageEvent event) {
        log.info("Received event from Kafka topic 'energy-usage': {}", event);
        if (event.deviceId() == null || event.energyConsumed() == null || event.timestamp() == null) {
            log.warn("Invalid event payload skipped: {}", event);
            return;
        }

        try {
            Point point = Point
                    .measurement("energy_usage")
                    .addTag("deviceId", String.valueOf(event.deviceId()))
                    .addField("energyConsumed", event.energyConsumed())
                    .time(event.timestamp(), WritePrecision.MS);

            influxDBClient.getWriteApiBlocking().writePoint(bucket, influxOrg, point);
            log.info("Successfully wrote timeseries point to InfluxDB: {}", point.toLineProtocol());
        } catch (Exception e) {
            log.error("Failed to write telemetry point to InfluxDB: {}", e.getMessage(), e);
        }
    }
}
