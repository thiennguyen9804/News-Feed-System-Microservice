package com.example.fanout_service.identity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MySqlUserSettingsReaderTest {
    @Mock
    private UserSettingsRepository repository;

    @Test
    void filtersMutedBlockedPrivateAndMissingSettings() {
        List<String> recipientIds = List.of("public", "muted", "blocked", "private", "missing");
        when(repository.findAllByUserIdIn(recipientIds)).thenReturn(List.of(
                new UserSettingsReadModel("public", Set.of(), Set.of(), "public"),
                new UserSettingsReadModel("muted", Set.of("author"), Set.of(), "public"),
                new UserSettingsReadModel("blocked", Set.of(), Set.of("author"), "public"),
                new UserSettingsReadModel("private", Set.of(), Set.of(), "PRIVATE")
        ));

        assertEquals(
                List.of("public", "missing"),
                new MySqlUserSettingsReader(repository)
                        .filterEligibleRecipients(recipientIds, "author")
        );
    }

    @Test
    void readsRecipientIdsInBoundedBatches() {
        List<String> recipientIds = java.util.stream.IntStream.range(0, 501)
                .mapToObj(index -> "user-" + index)
                .toList();

        when(repository.findAllByUserIdIn(recipientIds.subList(0, 500))).thenReturn(List.of());
        when(repository.findAllByUserIdIn(recipientIds.subList(500, 501))).thenReturn(List.of());

        assertEquals(
                recipientIds,
                new MySqlUserSettingsReader(repository).filterEligibleRecipients(recipientIds, "author")
        );
    }
}
