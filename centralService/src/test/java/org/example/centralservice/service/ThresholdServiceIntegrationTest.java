package org.example.centralservice.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.centralservice.model.Measurement;
import org.example.centralservice.model.SensorType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.rabbitmq.host=localhost",
        "spring.rabbitmq.port=5673",
        "threshold.temperature=35.0",
        "threshold.humidity=50.0",
        "spring.rabbitmq.listener.simple.auto-startup=true"
})
class ThresholdServiceIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void setUp() throws InterruptedException {
        // Setup log appender to capture log events
        Logger logger = (Logger) LoggerFactory.getLogger(ThresholdService.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        logger.addAppender(logAppender);
        logger.setLevel(Level.ERROR);
        
        // Wait for listener container to start and be ready
        // This ensures RabbitMQ listener is active before tests run
        Thread.sleep(2000);
    }

    @Test
    void testTemperatureThresholdExceeded_TriggersAlarm() throws Exception {
        logAppender.list.clear();
        
        Measurement measurement = new Measurement(
                "W1", "t1", SensorType.TEMPERATURE, 40.0, Instant.now()
        );
        String json = objectMapper.writeValueAsString(measurement);

        rabbitTemplate.convertAndSend("measurements.exchange", "measurements.raw", 
                json.getBytes());

        // Wait for message to be processed by RabbitMQ listener
        await().atMost(10, TimeUnit.SECONDS)
                .pollInterval(200, TimeUnit.MILLISECONDS)
                .until(() -> {
                    List<ILoggingEvent> events = logAppender.list;
                    return !events.isEmpty();
                });

        List<ILoggingEvent> logEvents = logAppender.list;
        assertFalse(logEvents.isEmpty(), 
                "Expected alarm to be logged. Check if RabbitMQ is running on port 5673 and listener is active.");
        assertTrue(logEvents.stream()
                .anyMatch(event -> event.getFormattedMessage().contains("[ALARM]")));
        assertTrue(logEvents.stream()
                .anyMatch(event -> event.getFormattedMessage().contains("TEMPERATURE=40.0 > 35.0°C")));
    }

    @Test
    void testTemperatureThresholdNotExceeded_NoAlarm() throws Exception {
        logAppender.list.clear();
        
        Measurement measurement = new Measurement(
                "W1", "t1", SensorType.TEMPERATURE, 30.0, Instant.now()
        );
        String json = objectMapper.writeValueAsString(measurement);
        
        rabbitTemplate.convertAndSend("measurements.exchange", "measurements.raw", 
                json.getBytes());

        // Wait a bit to ensure message is processed
        Thread.sleep(1000);

        List<ILoggingEvent> logEvents = logAppender.list;
        assertTrue(logEvents.stream()
                .noneMatch(event -> event.getFormattedMessage().contains("[ALARM]")));
    }

    @Test
    void testHumidityThresholdExceeded_TriggersAlarm() throws Exception {
        logAppender.list.clear();
        
        Measurement measurement = new Measurement(
                "W1", "h1", SensorType.HUMIDITY, 60.0, Instant.now()
        );
        String json = objectMapper.writeValueAsString(measurement);
        byte[] messageBytes = json.getBytes();

        rabbitTemplate.convertAndSend("measurements.exchange", "measurements.raw", messageBytes);

        // Wait for message to be processed by RabbitMQ listener
        await().atMost(10, TimeUnit.SECONDS)
                .pollInterval(200, TimeUnit.MILLISECONDS)
                .until(() -> {
                    List<ILoggingEvent> events = logAppender.list;
                    if (!events.isEmpty()) {
                        // Print all error logs for debugging
                        events.forEach(event -> 
                            System.out.println("Error log: " + event.getFormattedMessage())
                        );
                        return true;
                    }
                    return false;
                });

        List<ILoggingEvent> logEvents = logAppender.list;
        assertFalse(logEvents.isEmpty(), 
                "Expected alarm to be logged. Check if RabbitMQ is running on port 5673 and listener is active.");

        boolean hasAlarm = logEvents.stream()
                .anyMatch(event -> event.getFormattedMessage().contains("[ALARM]"));
        boolean hasHumidityAlarm = logEvents.stream()
                .anyMatch(event -> event.getFormattedMessage().contains("HUMIDITY=60.0 > 50.0%"));
        
        if (!hasAlarm) {
            // If no alarm, check if there were processing errors
            boolean hasError = logEvents.stream()
                    .anyMatch(event -> event.getFormattedMessage().contains("Error processing"));
            if (hasError) {
                fail("Message processing failed. Check error logs above.");
            } else {
                fail("No alarm was raised. Expected HUMIDITY=60.0 > 50.0% alarm. " +
                     "Verify: 1) RabbitMQ is running on port 5673, 2) Listener container is started, " +
                     "3) Queue 'measurements.raw' exists and is bound to exchange 'measurements.exchange'.");
            }
        }
        
        assertTrue(hasAlarm, "Alarm should be logged");
        assertTrue(hasHumidityAlarm, "Humidity alarm should contain 'HUMIDITY=60.0 > 50.0%'");
    }
}

