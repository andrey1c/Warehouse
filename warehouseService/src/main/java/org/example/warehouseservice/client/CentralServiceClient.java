package org.example.warehouseservice.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.warehouseservice.config.WarehouseProperties;
import org.example.warehouseservice.model.Measurement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.nio.charset.StandardCharsets;

@Component
public class CentralServiceClient {

    private static final Logger logger = LoggerFactory.getLogger(CentralServiceClient.class);

    private final RabbitTemplate rabbitTemplate;
    private final WarehouseProperties warehouseProperties;
    private final ObjectMapper objectMapper;

    public CentralServiceClient(RabbitTemplate rabbitTemplate,
                               WarehouseProperties warehouseProperties,
                               ObjectMapper objectMapper) {
        this.rabbitTemplate = rabbitTemplate;
        this.warehouseProperties = warehouseProperties;
        this.objectMapper = objectMapper;
    }

    public Mono<Void> publishMeasurement(Measurement measurement) {
        return Mono.fromCallable(() -> {
                    try {
                        String json = objectMapper.writeValueAsString(measurement);
                        String routingKey = warehouseProperties.getBrokerRoutingKey();
                        
                        rabbitTemplate.convertAndSend(
                                warehouseProperties.getBrokerExchange(),
                                routingKey,
                                json.getBytes(StandardCharsets.UTF_8)
                        );

                        logger.info("Published measurement: warehouseId={}, sensorId={}, type={}, value={}",
                                measurement.warehouseId(), measurement.sensorId(),
                                measurement.type(), measurement.value());

                        return null;
                    } catch (Exception e) {
                        logger.error("Error publishing measurement to broker", e);
                        throw new RuntimeException("Failed to publish measurement", e);
                    }
                })
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }
}

