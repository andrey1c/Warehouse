package org.example.warehouseservice.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    private static final Logger logger = LoggerFactory.getLogger(RabbitMQConfig.class);

    private final WarehouseProperties warehouseProperties;

    public RabbitMQConfig(WarehouseProperties warehouseProperties) {
        this.warehouseProperties = warehouseProperties;
    }

    @Bean
    public DirectExchange measurementsExchange() {
        return new DirectExchange(warehouseProperties.getBrokerExchange(), true, false);
    }

    @Bean
    public Queue measurementsQueue() {
        return new Queue("measurements.raw", true);
    }

    @Bean
    public Binding measurementsBinding() {
        return BindingBuilder
                .bind(measurementsQueue())
                .to(measurementsExchange())
                .with(warehouseProperties.getBrokerRoutingKey());
    }

    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory, MessageConverter messageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter);
        template.setMandatory(false);
        return template;
    }
}

