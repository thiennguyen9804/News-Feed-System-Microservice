package com.example.fanout_service.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface UserSettingsRepository extends JpaRepository<UserSettingsReadModel, String> {
    List<UserSettingsReadModel> findAllByUserIdIn(Collection<String> userIds);
}
