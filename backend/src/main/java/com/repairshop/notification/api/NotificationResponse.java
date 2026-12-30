package com.repairshop.notification.api;

import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.domain.NotificationStatus;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationEventType eventType,
        NotificationStatus status,
        int attempts,
        Instant nextAttemptAt,
        String lastError,
        Instant createdAt,
        Instant sentAt) {
}
