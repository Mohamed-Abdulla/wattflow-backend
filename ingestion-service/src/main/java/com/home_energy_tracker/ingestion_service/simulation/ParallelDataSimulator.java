package com.home_energy_tracker.ingestion_service.simulation;

import com.home_energy_tracker.ingestion_service.dto.BatchEnergyUsageRequest;
import com.home_energy_tracker.ingestion_service.dto.EnergyUsageDto;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class ParallelDataSimulator implements CommandLineRunner {

    private final RestTemplate restTemplate;
    private final Random random = new Random();

    public ParallelDataSimulator(RestTemplate pooledRestTemplate) {
        this.restTemplate = pooledRestTemplate;
    }

    @Value("${simulation.parallel-threads}")
    private int parallelThreads;

    @Value("${simulation.requests-per-interval}")
    private int requestsPerInterval;

    @Value("${simulation.endpoint}")
    private String ingestionEndpoint;

    private ExecutorService executorService;

    @PostConstruct
    public void init() {
        log.info("Initializing ParallelDataSimulator thread pool with {} threads...", parallelThreads);
        // Using a fixed thread pool with a custom named ThreadFactory for production readiness
        this.executorService = Executors.newFixedThreadPool(parallelThreads, new ThreadFactory() {
            private final AtomicInteger counter = new AtomicInteger(1);
            @Override
            public Thread newThread(@NonNull Runnable r) {
                Thread t = new Thread(r, "simulation-thread-" + counter.getAndIncrement());
                t.setDaemon(true);
                return t;
            }
        });
    }

    @Override
    public void run(String @NonNull ... args) throws Exception {
        log.info("ParallelDataSimulator runner registered.");
    }

    @Scheduled(fixedRateString = "${simulation.interval-ms}")
    public void sendMockData() {
        if (requestsPerInterval <= 0 || executorService == null) {
            return;
        }
        log.info("⚡ Starting simulation of {} energy usage telemetry data points across {} parallel threads...", requestsPerInterval, parallelThreads);

        int batchSize = requestsPerInterval / parallelThreads;
        int remainder = requestsPerInterval % parallelThreads;

        for (int i = 0; i < parallelThreads; i++) {
            int requestsForThread = batchSize + (i < remainder ? 1 : 0);
            if (requestsForThread <= 0) {
                continue;
            }
            executorService.submit(() -> {
                List<EnergyUsageDto> batchList = new ArrayList<>();
                for (int j = 0; j < requestsForThread; j++) {
                    EnergyUsageDto dto = EnergyUsageDto.builder()
                            .deviceId(random.nextLong(1, 200))
                            .energyConsumed(Math.round(random.nextDouble(0.0, 2.0) * 100.0) / 100.0)
                            .timestamp(LocalDateTime.now()
                                     .atZone(ZoneId.systemDefault()).toInstant())
                            .build();
                    batchList.add(dto);
                }

                try {
                    BatchEnergyUsageRequest requestPayload = new BatchEnergyUsageRequest(batchList);
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_JSON);
                    HttpEntity<BatchEnergyUsageRequest> request = new HttpEntity<>(requestPayload, headers);

                    // Re-target endpoint to use batch route
                    String batchEndpoint = ingestionEndpoint.endsWith("/batch") ? ingestionEndpoint : ingestionEndpoint + "/batch";
                    restTemplate.postForEntity(batchEndpoint, request, Void.class);
                    log.info("✅ Simulation thread completed. Sent {} telemetry requests in a single batch successfully.", requestsForThread);
                } catch (Exception e) {
                    log.error("❌ Simulation failed to send telemetry batch: {}", e.getMessage());
                }
            });
        }
    }

    @PreDestroy
    public void shutdown() {
        if (executorService != null) {
            executorService.shutdown();
            log.info("ParallelDataSimulator thread pool shut down.");
        }
    }
}
