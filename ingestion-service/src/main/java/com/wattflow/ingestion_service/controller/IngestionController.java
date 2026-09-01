package com.wattflow.ingestion_service.controller;

import com.wattflow.ingestion_service.api.IngestionApi;
import com.wattflow.ingestion_service.dto.BatchEnergyUsageRequest;
import com.wattflow.ingestion_service.dto.EnergyUsageDto;
import com.wattflow.ingestion_service.service.IngestionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class IngestionController implements IngestionApi {

    private final IngestionService ingestionService;

    public IngestionController(IngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_ingestion:write') and (hasRole('DEVELOPER') or hasRole('ADMIN') or authentication.tokenAttributes['azp'] == 'wattflow-ingestion')")
    public void ingestData(EnergyUsageDto usageDto) {
        ingestionService.ingestEnergyUsage(usageDto);
    }

    @Override
    @PreAuthorize("hasAuthority('SCOPE_ingestion:write') and (hasRole('DEVELOPER') or hasRole('ADMIN') or authentication.tokenAttributes['azp'] == 'wattflow-ingestion')")
    public void ingestBatch(BatchEnergyUsageRequest batchRequest) {
        ingestionService.ingestEnergyUsageBatch(batchRequest);
    }
}
