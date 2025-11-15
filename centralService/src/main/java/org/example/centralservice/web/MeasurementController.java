package org.example.centralservice.web;

import org.example.centralservice.config.ThresholdProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class MeasurementController {

    private final ThresholdProperties thresholdProperties;

    public MeasurementController(ThresholdProperties thresholdProperties) {
        this.thresholdProperties = thresholdProperties;
    }

    @GetMapping("/thresholds")
    public Map<String, Double> getThresholds() {
        return Map.of(
                "temperature", thresholdProperties.getTemperature(),
                "humidity", thresholdProperties.getHumidity()
        );
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP", "service", "Central Monitoring Service");
    }
}

