package com.example.fanout_service.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FanoutRabbitConfigurationTest {
    private final FanoutRabbitConfiguration configuration = new FanoutRabbitConfiguration();

    @Test
    void declaresDurablePostQueueWithDeadLetterRoute() {
        var queue = configuration.postPublishedQueue("events", "events.dlq");

        assertEquals("events", queue.getName());
        assertEquals(true, queue.isDurable());
        assertEquals("", queue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("events.dlq", queue.getArguments().get("x-dead-letter-routing-key"));
    }

    @Test
    void declaresDurableDeliveryQueueWithDeadLetterRoute() {
        var queue = configuration.fanoutDeliveryQueue("deliveries", "deliveries.dlq");

        assertEquals("deliveries", queue.getName());
        assertEquals(true, queue.isDurable());
        assertEquals("", queue.getArguments().get("x-dead-letter-exchange"));
        assertEquals("deliveries.dlq", queue.getArguments().get("x-dead-letter-routing-key"));
    }
}
