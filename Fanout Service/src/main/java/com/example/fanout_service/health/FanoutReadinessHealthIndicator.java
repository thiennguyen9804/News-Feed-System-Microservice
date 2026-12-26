package com.example.fanout_service.health;

import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

@Component("fanoutRabbit")
public class FanoutReadinessHealthIndicator implements HealthIndicator {
    private final ConnectionFactory connectionFactory;

    public FanoutReadinessHealthIndicator(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Health health() {
        try (var connection = connectionFactory.createConnection()) {
            if (connection.isOpen()) {
                return Health.up().withDetail("broker", "connected").build();
            }
            return Health.down().withDetail("broker", "connection closed").build();
        } catch (AmqpException exception) {
            return Health.down(exception).withDetail("broker", "unavailable").build();
        }
    }
}
