package org.example.warehouseservice.udp;

import org.example.warehouseservice.config.WarehouseProperties;
import org.example.warehouseservice.model.Measurement;
import org.example.warehouseservice.model.SensorType;
import org.example.warehouseservice.service.MeasurementForwarder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UdpSensorListenerTest {

    @Mock
    private WarehouseProperties warehouseProperties;

    @Mock
    private MeasurementForwarder measurementForwarder;

    private UdpSensorListener udpSensorListener;

    @BeforeEach
    void setUp() {
        when(warehouseProperties.getId()).thenReturn("W1");
        lenient().when(measurementForwarder.forward(any(Measurement.class))).thenReturn(Mono.empty());
        udpSensorListener = new UdpSensorListener(warehouseProperties, measurementForwarder);
    }

    @Test
    void testValidTemperaturePacketParsing() {
        String packet = "sensor_id=t1; value=30";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        ArgumentCaptor<Measurement> measurementCaptor = ArgumentCaptor.forClass(Measurement.class);
        verify(measurementForwarder, times(1)).forward(measurementCaptor.capture());
        
        Measurement measurement = measurementCaptor.getValue();
        assertEquals("W1", measurement.warehouseId());
        assertEquals("t1", measurement.sensorId());
        assertEquals(SensorType.TEMPERATURE, measurement.type());
        assertEquals(30.0, measurement.value());
        assertNotNull(measurement.timestamp());
    }

    @Test
    void testInvalidPacketFormat_MissingSensorId() {
        String packet = "value=30";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        verify(measurementForwarder, never()).forward(any());
    }

    @Test
    void testInvalidPacketFormat_EmptyString() {
        String packet = "";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        verify(measurementForwarder, never()).forward(any());
    }

    @Test
    void testMalformedValue_NonNumeric() {
        String packet = "sensor_id=t1; value=abc";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        verify(measurementForwarder, never()).forward(any());
    }

    @Test
    void testPacketWithWhitespace() {
        String packet = "  sensor_id=t1; value=30  ";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        ArgumentCaptor<Measurement> measurementCaptor = ArgumentCaptor.forClass(Measurement.class);
        verify(measurementForwarder, times(1)).forward(measurementCaptor.capture());
        
        Measurement measurement = measurementCaptor.getValue();
        assertEquals("t1", measurement.sensorId());
        assertEquals(30.0, measurement.value());
    }

    @Test
    void testDecimalValue() {
        String packet = "sensor_id=t1; value=30.5";
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        ArgumentCaptor<Measurement> measurementCaptor = ArgumentCaptor.forClass(Measurement.class);
        verify(measurementForwarder, times(1)).forward(measurementCaptor.capture());
        
        Measurement measurement = measurementCaptor.getValue();
        assertEquals(30.5, measurement.value());
    }

    @Test
    void testForwarderErrorHandling() {
        String packet = "sensor_id=t1; value=30";
        when(measurementForwarder.forward(any(Measurement.class)))
                .thenReturn(Mono.error(new RuntimeException("Forwarding failed")));
        
        StepVerifier.create(udpSensorListener.processTemperaturePacket(packet))
                .verifyComplete();

        verify(measurementForwarder, times(1)).forward(any(Measurement.class));
    }
}

