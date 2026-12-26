package com.example.fanout_service.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface UserRepository extends JpaRepository<UserReadModel, String> {
    List<UserReadModel> findAllByIdIn(Collection<String> ids);
}
