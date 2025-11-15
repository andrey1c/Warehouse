package org.example.centralservice.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.example.centralservice.config.ThresholdProperties;
import org.example.centralservice.model.Measurement;
import org.example.centralservice.model.SensorType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ThresholdServiceTest {

    @Mock
    private ThresholdProperties thresholdProperties;

    private ObjectMapper objectMapper;
    private ThresholdService thresholdService;
    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        thresholdService = new ThresholdService(thresholdProperties, objectMapper);
        
        // Setup log appender to capture log events
        Logger logger = (Logger) LoggerFactory.getLogger(ThresholdService.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
        logger.setLevel(Level.ERROR);
    }

    @Test
    void testTemperatureThresholdExceeded_TriggersAlarm() throws Exception {
        when(thresholdProperties.getTemperature()).thenReturn(35.0);
        
        Measurement measurement = new Measurement(
                "W1", "t1", SensorType.TEMPERATURE, 40.0, Instant.now()
        );
        String json = objectMapper.writeValueAsString(measurement);
        byte[] messageBytes = json.getBytes();

        thresholdService.processMeasurement(messageBytes);

        List<ILoggingEvent> logEvents = logAppender.list;
        assertEquals(1, logEvents.size());
        assertTrue(logEvents.get(0).getFormattedMessage().contains("[ALARM]"));
        assertTrue(logEvents.get(0).getFormattedMessage().contains("TEMPERATURE=40.0 > 35.0°C"));
    }

    @Test
    void testTemperatureThresholdNotExceeded_NoAlarm() throws Exception {
        when(thresholdProperties.getTemperature()).thenReturn(35.0);
        
        Measurement measurement = new Measurement(
                "W1", "t1", SensorType.TEMPERATURE, 30.0, Instant.now()
        );
        String json = objectMapper.writeValueAsString(measurement);
        byte[] messageBytes = json.getBytes();

        thresholdService.processMeasurement(messageBytes);

        List<ILoggingEvent> logEvents = logAppender.list;
        assertEquals(0, logEvents.size());
    }
}

