package com.example.fanout_service.ports;

import java.util.List;

public interface SocialGraphPort {
    boolean isCelebrity(String authorId);

    List<String> getFollowerIds(String authorId);
}
