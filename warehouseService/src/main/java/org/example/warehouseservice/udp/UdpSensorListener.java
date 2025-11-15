package org.example.warehouseservice.udp;

import org.example.warehouseservice.config.WarehouseProperties;
import org.example.warehouseservice.model.Measurement;
import org.example.warehouseservice.model.SensorType;
import org.example.warehouseservice.service.MeasurementForwarder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class UdpSensorListener {

    private static final Logger logger = LoggerFactory.getLogger(UdpSensorListener.class);
    private static final Pattern SENSOR_PATTERN = Pattern.compile("sensor_id=([^;]+);\\s*value=([\\d.]+)");

    private final WarehouseProperties warehouseProperties;
    private final MeasurementForwarder measurementForwarder;

    public UdpSensorListener(WarehouseProperties warehouseProperties, 
                            MeasurementForwarder measurementForwarder) {
        this.warehouseProperties = warehouseProperties;
        this.measurementForwarder = measurementForwarder;
    }

    public Mono<Void> processTemperaturePacket(String packet) {
        return parsePacket(packet, SensorType.TEMPERATURE)
                .flatMap(measurementForwarder::forward)
                .doOnError(error -> logger.error("Error processing temperature packet: {}", packet, error))
                .onErrorResume(error -> Mono.empty());
    }

    public Mono<Void> processHumidityPacket(String packet) {
        return parsePacket(packet, SensorType.HUMIDITY)
                .flatMap(measurementForwarder::forward)
                .doOnError(error -> logger.error("Error processing humidity packet: {}", packet, error))
                .onErrorResume(error -> Mono.empty());
    }

    private Mono<Measurement> parsePacket(String packet, SensorType sensorType) {
        try {
            Matcher matcher = SENSOR_PATTERN.matcher(packet.trim());
            if (!matcher.find()) {
                logger.warn("Invalid packet format: {}", packet);
                return Mono.error(new IllegalArgumentException("Invalid packet format: " + packet));
            }

            String sensorId = matcher.group(1);
            double value = Double.parseDouble(matcher.group(2));

            Measurement measurement = new Measurement(
                    warehouseProperties.getId(),
                    sensorId,
                    sensorType,
                    value,
                    Instant.now()
            );

            logger.debug("Parsed measurement: warehouseId={}, sensorId={}, type={}, value={}",
                    measurement.warehouseId(), measurement.sensorId(), 
                    measurement.type(), measurement.value());

            return Mono.just(measurement);
        } catch (Exception e) {
            logger.error("Error parsing packet: {}", packet, e);
            return Mono.error(e);
        }
    }
}

