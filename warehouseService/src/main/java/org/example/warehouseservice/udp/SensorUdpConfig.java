package org.example.warehouseservice.udp;

import io.netty.channel.ChannelOption;
import org.example.warehouseservice.config.WarehouseProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.netty.Connection;
import reactor.netty.udp.UdpServer;

import jakarta.annotation.PreDestroy;
import java.nio.charset.StandardCharsets;

@Configuration
public class SensorUdpConfig {

    private static final Logger logger = LoggerFactory.getLogger(SensorUdpConfig.class);

    private final WarehouseProperties warehouseProperties;
    private Connection temperatureConnection;
    private Connection humidityConnection;

    public SensorUdpConfig(WarehouseProperties warehouseProperties) {
        this.warehouseProperties = warehouseProperties;
    }

    @Bean
    public Connection temperatureUdpServer(UdpSensorListener sensorListener) {
        logger.info("Starting Temperature UDP server on port {}", warehouseProperties.getTemperaturePort());
        temperatureConnection = UdpServer.create()
                .port(warehouseProperties.getTemperaturePort())
                .option(ChannelOption.SO_REUSEADDR, true)
                .handle((inbound, outbound) -> {
                    inbound.receive()
                            .asString(StandardCharsets.UTF_8)
                            .flatMap(sensorListener::processTemperaturePacket)
                            .subscribe();
                    return outbound.neverComplete();
                })
                .bind()
                .block();
        logger.info("Temperature UDP server started successfully on port {}", warehouseProperties.getTemperaturePort());
        return temperatureConnection;
    }

    @Bean
    public Connection humidityUdpServer(UdpSensorListener sensorListener) {
        logger.info("Starting Humidity UDP server on port {}", warehouseProperties.getHumidityPort());
        humidityConnection = UdpServer.create()
                .port(warehouseProperties.getHumidityPort())
                .option(ChannelOption.SO_REUSEADDR, true)
                .handle((inbound, outbound) -> {
                    inbound.receive()
                            .asString(StandardCharsets.UTF_8)
                            .flatMap(sensorListener::processHumidityPacket)
                            .subscribe();
                    return outbound.neverComplete();
                })
                .bind()
                .block();
        logger.info("Humidity UDP server started successfully on port {}", warehouseProperties.getHumidityPort());
        return humidityConnection;
    }

    @PreDestroy
    public void shutdown() {
        logger.info("Shutting down UDP servers...");
        if (temperatureConnection != null) {
            temperatureConnection.disposeNow();
        }
        if (humidityConnection != null) {
            humidityConnection.disposeNow();
        }
        logger.info("UDP servers shut down");
    }
}

