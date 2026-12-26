package com.example.fanout_service.messaging;

import com.example.fanout_service.application.FanoutApplicationService;
import com.example.fanout_service.application.FanoutTaskPublisher;
import com.example.fanout_service.ports.SocialGraphPort;
import com.example.fanout_service.ports.UserQueryPort;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.listener.AbstractMessageListenerContainer;
import org.springframework.amqp.rabbit.listener.RabbitListenerEndpointRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class FanoutDeliveryPublisherBoundaryTest {
    @Autowired
    private RabbitListenerEndpointRegistry registry;
    @Autowired
    private ApplicationContext context;

    @Test
    void publishesOneDeliveryMessagePerEligibleRecipient() {
        SocialGraphPort socialGraphPort = mock(SocialGraphPort.class);
        UserQueryPort userQueryPort = mock(UserQueryPort.class);
        FanoutTaskPublisher taskPublisher = mock(FanoutTaskPublisher.class);
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-25T10:15:30Z");

        when(socialGraphPort.isCelebrity("author-1")).thenReturn(false);
        when(socialGraphPort.getFollowerIds("author-1")).thenReturn(List.of("user-1", "user-2"));
        when(userQueryPort.filterEligibleRecipients(List.of("user-1", "user-2"), "author-1"))
                .thenReturn(List.of("user-1", "user-2"));

        new FanoutApplicationService(socialGraphPort, userQueryPort, taskPublisher)
                .onPostPublished(new PostPublishedMessage("event-1", "post-1", "author-1", createdAt));

        verify(taskPublisher).publish(new FanoutPostToUserMessage("post-1", "user-1", createdAt));
        verify(taskPublisher).publish(new FanoutPostToUserMessage("post-1", "user-2", createdAt));
    }

    @Test
    void postPublishedIsTheOnlyQueueConsumerAndFeedWriteHttpClientIsAbsent() {
        var containers = registry.getListenerContainers();

        assertEquals(1, containers.size());
        var listenerContainer = (AbstractMessageListenerContainer) containers.iterator().next();
        assertEquals(List.of("fanout.post-published-test"), List.of(listenerContainer.getQueueNames()));

        assertTrue(context.containsBean("postPublishedRabbitListener"));
        assertFalse(context.containsBean("fanoutPostToUserListener"));
        assertFalse(context.containsBean("fanoutPortClients"));
    }
}
