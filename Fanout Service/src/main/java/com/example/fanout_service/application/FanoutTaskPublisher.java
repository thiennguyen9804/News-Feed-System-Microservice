package com.example.fanout_service.application;

import com.example.fanout_service.messaging.FanoutPostToUserMessage;

public interface FanoutTaskPublisher {
    void publish(FanoutPostToUserMessage message);
}
