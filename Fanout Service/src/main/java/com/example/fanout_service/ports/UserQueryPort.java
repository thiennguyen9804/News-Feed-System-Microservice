package com.example.fanout_service.ports;

import java.util.List;

public interface UserQueryPort {
    List<String> filterEligibleRecipients(List<String> recipientIds, String authorId);
}
