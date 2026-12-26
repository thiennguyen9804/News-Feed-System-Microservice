package com.example.fanout_service.integration;

import com.example.fanout_service.application.FanoutApplicationService;
import com.example.fanout_service.application.FanoutTaskPublisher;
import com.example.fanout_service.messaging.FanoutPostToUserMessage;
import com.example.fanout_service.messaging.PostPublishedMessage;
import com.example.fanout_service.ports.SocialGraphPort;
import com.example.fanout_service.ports.UserQueryPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DirectDataAccessIntegrationTest {
    @Mock
    private SocialGraphPort socialGraphPort;
    @Mock
    private UserQueryPort userQueryPort;
    @Mock
    private FanoutTaskPublisher taskPublisher;

    @Test
    void ordinaryAuthorPublishesOnlyDirectlyFilteredRecipients() {
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-25T10:15:30Z");
        when(socialGraphPort.isCelebrity("author")).thenReturn(false);
        when(socialGraphPort.getFollowerIds("author"))
                .thenReturn(List.of("eligible", "muted"));
        when(userQueryPort.filterEligibleRecipients(List.of("eligible", "muted"), "author"))
                .thenReturn(List.of("eligible"));

        new FanoutApplicationService(socialGraphPort, userQueryPort, taskPublisher)
                .onPostPublished(new PostPublishedMessage("event", "post", "author", createdAt));

        verify(taskPublisher).publish(new FanoutPostToUserMessage("post", "eligible", createdAt));
        verify(taskPublisher, never()).publish(new FanoutPostToUserMessage("post", "muted", createdAt));
    }

    @Test
    void celebrityAuthorCreatesNoPartialFanout() {
        when(socialGraphPort.isCelebrity("celebrity")).thenReturn(true);

        new FanoutApplicationService(socialGraphPort, userQueryPort, taskPublisher)
                .onPostPublished(new PostPublishedMessage(
                        "event",
                        "post",
                        "celebrity",
                        OffsetDateTime.parse("2026-12-25T10:15:30Z")
                ));

        verify(socialGraphPort, never()).getFollowerIds("celebrity");
        verify(taskPublisher, never()).publish(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void storeFailurePropagatesAndCreatesNoTasks() {
        when(socialGraphPort.isCelebrity("author"))
                .thenThrow(new IllegalStateException("Neo4j unavailable"));

        assertThrows(
                IllegalStateException.class,
                () -> new FanoutApplicationService(socialGraphPort, userQueryPort, taskPublisher)
                        .onPostPublished(new PostPublishedMessage(
                                "event",
                                "post",
                                "author",
                                OffsetDateTime.parse("2026-12-25T10:15:30Z")
                        ))
        );
        verify(taskPublisher, never()).publish(org.mockito.ArgumentMatchers.any());
    }
}
