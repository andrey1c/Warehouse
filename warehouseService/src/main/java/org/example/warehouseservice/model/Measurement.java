package org.example.warehouseservice.model;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;

public record Measurement(
        String warehouseId,
        String sensorId,
        SensorType type,
        double value,
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss.SSSZ", timezone = "UTC")
        Instant timestamp
) {
}

