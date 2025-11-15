package org.example.warehouseservice.service;

import org.example.warehouseservice.client.CentralServiceClient;
import org.example.warehouseservice.model.Measurement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class MeasurementForwarder {

    private static final Logger logger = LoggerFactory.getLogger(MeasurementForwarder.class);

    private final CentralServiceClient centralServiceClient;

    public MeasurementForwarder(CentralServiceClient centralServiceClient) {
        this.centralServiceClient = centralServiceClient;
    }

    public Mono<Void> forward(Measurement measurement) {
        logger.debug("Forwarding measurement: {}", measurement);
        return centralServiceClient.publishMeasurement(measurement)
                .doOnSuccess(v -> logger.debug("Successfully forwarded measurement: {}", measurement))
                .doOnError(error -> logger.error("Failed to forward measurement: {}", measurement, error));
    }
}

