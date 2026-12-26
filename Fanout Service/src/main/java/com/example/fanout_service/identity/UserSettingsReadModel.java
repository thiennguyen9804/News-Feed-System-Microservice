package com.example.fanout_service.identity;

import jakarta.persistence.ElementCollection;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "user_settings")
public class UserSettingsReadModel {
    @Id
    private String userId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_settings_muted_user_ids", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "muted_user_ids")
    private Set<String> mutedUserIds = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_settings_blocked_user_ids", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "blocked_user_ids")
    private Set<String> blockedUserIds = new HashSet<>();

    private String visibility = "public";

    protected UserSettingsReadModel() {
    }

    public UserSettingsReadModel(
            String userId,
            Set<String> mutedUserIds,
            Set<String> blockedUserIds,
            String visibility
    ) {
        this.userId = userId;
        this.mutedUserIds = mutedUserIds == null ? new HashSet<>() : new HashSet<>(mutedUserIds);
        this.blockedUserIds = blockedUserIds == null ? new HashSet<>() : new HashSet<>(blockedUserIds);
        this.visibility = visibility == null || visibility.isBlank() ? "public" : visibility;
    }

    public String getUserId() {
        return userId;
    }

    public Set<String> getMutedUserIds() {
        return mutedUserIds;
    }

    public Set<String> getBlockedUserIds() {
        return blockedUserIds;
    }

    public String getVisibility() {
        return visibility;
    }
}
