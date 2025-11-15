package org.example.centralservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.centralservice.config.ThresholdProperties;
import org.example.centralservice.model.Alarm;
import org.example.centralservice.model.Measurement;
import org.example.centralservice.model.SensorType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class ThresholdService {

    private static final Logger logger = LoggerFactory.getLogger(ThresholdService.class);

    private final ThresholdProperties thresholdProperties;
    private final ObjectMapper objectMapper;

    public ThresholdService(ThresholdProperties thresholdProperties, ObjectMapper objectMapper) {
        this.thresholdProperties = thresholdProperties;
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "measurements.raw")
    public void processMeasurement(byte[] messageBytes) {
        try {
            String message = new String(messageBytes, java.nio.charset.StandardCharsets.UTF_8);
            Measurement measurement = objectMapper.readValue(message, Measurement.class);
            logger.debug("Received measurement: warehouseId={}, sensorId={}, type={}, value={}",
                    measurement.warehouseId(), measurement.sensorId(),
                    measurement.type(), measurement.value());

            checkThreshold(measurement);
        } catch (Exception e) {
            logger.error("Error processing measurement message: {}", 
                    new String(messageBytes, java.nio.charset.StandardCharsets.UTF_8), e);
        }
    }

    private void checkThreshold(Measurement measurement) {
        double threshold;
        SensorType type = measurement.type();

        if (type == SensorType.TEMPERATURE) {
            threshold = thresholdProperties.getTemperature();
        } else if (type == SensorType.HUMIDITY) {
            threshold = thresholdProperties.getHumidity();
        } else {
            logger.warn("Unknown sensor type: {}", type);
            return;
        }

        if (measurement.value() > threshold) {
            Alarm alarm = new Alarm(measurement, threshold);
            raiseAlarm(alarm);
        } else {
            logger.debug("Measurement within threshold: {}={} <= {}", type, measurement.value(), threshold);
        }
    }

    private void raiseAlarm(Alarm alarm) {
        logger.error(alarm.toString());
    }
}

