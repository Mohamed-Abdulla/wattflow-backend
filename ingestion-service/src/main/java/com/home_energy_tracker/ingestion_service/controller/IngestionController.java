package com.home_energy_tracker.ingestion_service.controller;

import com.home_energy_tracker.ingestion_service.api.IngestionApi;
import com.home_energy_tracker.ingestion_service.dto.BatchEnergyUsageRequest;
import com.home_energy_tracker.ingestion_service.dto.EnergyUsageDto;
import com.home_energy_tracker.ingestion_service.service.IngestionService;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngestionController implements IngestionApi {

    private final IngestionService ingestionService;

    public IngestionController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @Override
    public void ingestData(EnergyUsageDto usageDto) {
        ingestionService.ingestEnergyUsage(usageDto);
    }

    @Override
    public void ingestBatch(BatchEnergyUsageRequest batchRequest) {
        ingestionService.ingestEnergyUsageBatch(batchRequest);
    }
}
