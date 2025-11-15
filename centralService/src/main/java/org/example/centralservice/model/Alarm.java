package org.example.centralservice.model;

public record Alarm(
        Measurement measurement,
        double threshold
) {
    @Override
    public String toString() {
        String unit = measurement.type() == SensorType.TEMPERATURE ? "°C" : "%";
        return String.format("[ALARM] Warehouse=%s sensor=%s %s=%.1f > %.1f%s",
                measurement.warehouseId(), 
                measurement.sensorId(), 
                measurement.type(), 
                measurement.value(), 
                threshold, 
                unit);
    }
}

