package org.example.warehouseservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "warehouse")
public class WarehouseProperties {
    private String id = "W1";
    private int temperaturePort = 3344;
    private int humidityPort = 3355;
    private String brokerExchange = "measurements.exchange";
    private String brokerRoutingKey = "measurements.raw";

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getTemperaturePort() {
        return temperaturePort;
    }

    public void setTemperaturePort(int temperaturePort) {
        this.temperaturePort = temperaturePort;
    }

    public int getHumidityPort() {
        return humidityPort;
    }

    public void setHumidityPort(int humidityPort) {
        this.humidityPort = humidityPort;
    }

    public String getBrokerExchange() {
        return brokerExchange;
    }

    public void setBrokerExchange(String brokerExchange) {
        this.brokerExchange = brokerExchange;
    }

    public String getBrokerRoutingKey() {
        return brokerRoutingKey;
    }

    public void setBrokerRoutingKey(String brokerRoutingKey) {
        this.brokerRoutingKey = brokerRoutingKey;
    }
}

