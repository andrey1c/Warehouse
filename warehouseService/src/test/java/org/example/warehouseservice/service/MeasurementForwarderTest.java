package org.example.warehouseservice.service;

import org.example.warehouseservice.client.CentralServiceClient;
import org.example.warehouseservice.model.Measurement;
import org.example.warehouseservice.model.SensorType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MeasurementForwarderTest {

    @Mock
    private CentralServiceClient centralServiceClient;

    private MeasurementForwarder measurementForwarder;

    @BeforeEach
    void setUp() {
        measurementForwarder = new MeasurementForwarder(centralServiceClient);
    }

    @Test
    void testSuccessfulForwarding() {
        Measurement measurement = new Measurement(
                "W1", "t1", SensorType.TEMPERATURE, 30.0, Instant.now()
        );

        when(centralServiceClient.publishMeasurement(any(Measurement.class)))
                .thenReturn(Mono.empty());

        StepVerifier.create(measurementForwarder.forward(measurement))
                .verifyComplete();

        ArgumentCaptor<Measurement> measurementCaptor = ArgumentCaptor.forClass(Measurement.class);
        verify(centralServiceClient, times(1)).publishMeasurement(measurementCaptor.capture());
        
        Measurement captured = measurementCaptor.getValue();
        assertEquals("W1", captured.warehouseId());
        assertEquals("t1", captured.sensorId());
        assertEquals(SensorType.TEMPERATURE, captured.type());
        assertEquals(30.0, captured.value());
    }

    @Test
    void testErrorHandlingWhenClientFails() {
        Measurement measurement = new Measurement(
                "W1", "h1", SensorType.HUMIDITY, 40.0, Instant.now()
        );

        RuntimeException error = new RuntimeException("RabbitMQ connection failed");
        when(centralServiceClient.publishMeasurement(any(Measurement.class)))
                .thenReturn(Mono.error(error));

        StepVerifier.create(measurementForwarder.forward(measurement))
                .expectError(RuntimeException.class)
                .verify();

        verify(centralServiceClient, times(1)).publishMeasurement(measurement);
    }
}

