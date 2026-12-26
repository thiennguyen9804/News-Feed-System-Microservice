package com.example.fanout_service.application;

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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FanoutApplicationServiceTest {
    @Mock
    private SocialGraphPort socialGraphPort;
    @Mock
    private UserQueryPort userQueryPort;
    @Mock
    private FanoutTaskPublisher taskPublisher;

    private FanoutApplicationService service() {
        return new FanoutApplicationService(socialGraphPort, userQueryPort, taskPublisher);
    }

    @Test
    void publishesTasksOnlyForEligibleFollowers() {
        OffsetDateTime createdAt = OffsetDateTime.parse("2026-12-25T10:15:30+07:00");
        PostPublishedMessage event = new PostPublishedMessage("evt-1", "post-1", "author-1", createdAt);
        when(socialGraphPort.isCelebrity("author-1")).thenReturn(false);
        when(socialGraphPort.getFollowerIds("author-1")).thenReturn(List.of("user-1", "user-2"));
        when(userQueryPort.filterEligibleRecipients(List.of("user-1", "user-2"), "author-1"))
                .thenReturn(List.of("user-2"));

        service().onPostPublished(event);

        verify(taskPublisher).publish(new FanoutPostToUserMessage("post-1", "user-2", createdAt));
        verify(taskPublisher, never()).publish(new FanoutPostToUserMessage("post-1", "user-1", createdAt));
    }

    @Test
    void celebrityAuthorSkipsFollowerAndPreferenceLookups() {
        when(socialGraphPort.isCelebrity("author-1")).thenReturn(true);

        service().onPostPublished(new PostPublishedMessage(
                "evt-1",
                "post-1",
                "author-1",
                OffsetDateTime.parse("2026-12-25T10:15:30Z")
        ));

        verify(socialGraphPort, never()).getFollowerIds("author-1");
        verify(userQueryPort, never()).filterEligibleRecipients(org.mockito.ArgumentMatchers.anyList(), org.mockito.ArgumentMatchers.anyString());
        verify(taskPublisher, never()).publish(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void noEligibleFollowersProducesNoTasks() {
        when(socialGraphPort.isCelebrity("author-1")).thenReturn(false);
        when(socialGraphPort.getFollowerIds("author-1")).thenReturn(List.of());
        when(userQueryPort.filterEligibleRecipients(List.of(), "author-1")).thenReturn(List.of());

        service().onPostPublished(new PostPublishedMessage(
                "evt-1",
                "post-1",
                "author-1",
                OffsetDateTime.parse("2026-12-25T10:15:30Z")
        ));

        verify(taskPublisher, never()).publish(org.mockito.ArgumentMatchers.any());
    }
}
