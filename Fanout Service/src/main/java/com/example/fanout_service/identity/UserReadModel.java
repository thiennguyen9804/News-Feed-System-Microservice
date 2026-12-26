package com.example.fanout_service.identity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
public class UserReadModel {
    @Id
    private String id;
    private String username;
    private String avatarUrl;

    protected UserReadModel() {
    }

    public UserReadModel(String id, String username, String avatarUrl) {
        this.id = id;
        this.username = username;
        this.avatarUrl = avatarUrl;
    }

    public String getId() {
        return id;
    }
}
