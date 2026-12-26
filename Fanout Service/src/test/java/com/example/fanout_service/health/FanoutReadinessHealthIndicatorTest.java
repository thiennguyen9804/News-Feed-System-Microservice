package com.example.fanout_service.health;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpConnectException;
import org.springframework.amqp.rabbit.connection.Connection;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class FanoutReadinessHealthIndicatorTest {
    @Test
    void reportsUpWhenRabbitConnectionIsOpen() {
        ConnectionFactory connectionFactory = mock(ConnectionFactory.class);
        Connection connection = mock(Connection.class);
        when(connectionFactory.createConnection()).thenReturn(connection);
        when(connection.isOpen()).thenReturn(true);

        var health = new FanoutReadinessHealthIndicator(connectionFactory).health();

        assertEquals("UP", health.getStatus().getCode());
    }

    @Test
    void reportsDownWhenRabbitConnectionFails() {
        ConnectionFactory connectionFactory = mock(ConnectionFactory.class);
        when(connectionFactory.createConnection()).thenThrow(new AmqpConnectException(
                new IllegalStateException("broker unavailable")
        ));

        var health = new FanoutReadinessHealthIndicator(connectionFactory).health();

        assertEquals("DOWN", health.getStatus().getCode());
    }
}
