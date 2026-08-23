package com.home_energy_tracker.ingestion_service.service;

import com.home_energy_tracker.ingestion_service.dto.BatchEnergyUsageRequest;
import com.home_energy_tracker.ingestion_service.dto.EnergyUsageDto;
import com.home_energy_tracker.kafka.event.EnergyUsageEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class IngestionService {

    private final KafkaTemplate<String, EnergyUsageEvent> kafkaTemplate;

    public IngestionService(KafkaTemplate<String, EnergyUsageEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void ingestEnergyUsage(EnergyUsageDto input) {
        // Convert DTO to Event
        EnergyUsageEvent event = EnergyUsageEvent.builder()
                .deviceId(input.deviceId())
                .energyConsumed(input.energyConsumed())
                .timestamp(input.timestamp())
                .build();

        // Send to Kafka Topic
        kafkaTemplate.send("energy-usage", event);
    }

    public void ingestEnergyUsageBatch(BatchEnergyUsageRequest batchRequest) {
        if (batchRequest.telemetry() != null) {
            for (EnergyUsageDto input : batchRequest.telemetry()) {
                ingestEnergyUsage(input);
            }
        }
    }
}
