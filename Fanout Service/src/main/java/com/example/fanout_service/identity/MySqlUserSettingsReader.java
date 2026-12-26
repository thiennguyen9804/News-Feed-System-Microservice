package com.example.fanout_service.identity;

import com.example.fanout_service.ports.UserQueryPort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class MySqlUserSettingsReader implements UserQueryPort {
    static final int BATCH_SIZE = 500;

    private final UserSettingsRepository settingsRepository;

    public MySqlUserSettingsReader(UserSettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    @Override
    public List<String> filterEligibleRecipients(List<String> recipientIds, String authorId) {
        if (recipientIds == null || recipientIds.isEmpty()) {
            return List.of();
        }

        Map<String, UserSettingsReadModel> settingsByUserId = new HashMap<>();
        for (int start = 0; start < recipientIds.size(); start += BATCH_SIZE) {
            int end = Math.min(start + BATCH_SIZE, recipientIds.size());
            List<String> batch = recipientIds.subList(start, end);
            for (UserSettingsReadModel settings : settingsRepository.findAllByUserIdIn(batch)) {
                settingsByUserId.put(settings.getUserId(), settings);
            }
        }

        List<String> eligible = new ArrayList<>();
        for (String recipientId : recipientIds) {
            UserSettingsReadModel settings = settingsByUserId.get(recipientId);
            if (settings == null) {
                eligible.add(recipientId);
                continue;
            }
            if (settings.getMutedUserIds().contains(authorId)
                    || settings.getBlockedUserIds().contains(authorId)
                    || "private".equalsIgnoreCase(settings.getVisibility())) {
                continue;
            }
            eligible.add(recipientId);
        }
        return eligible;
    }
}
