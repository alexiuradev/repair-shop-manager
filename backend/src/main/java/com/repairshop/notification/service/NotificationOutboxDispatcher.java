package com.repairshop.notification.service;

import com.repairshop.notification.domain.NotificationStatus;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
public class NotificationOutboxDispatcher {

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationOutboxProcessor processor;

    public NotificationOutboxDispatcher(
            NotificationOutboxRepository outboxRepository,
            NotificationOutboxProcessor processor) {
        this.outboxRepository = outboxRepository;
        this.processor = processor;
    }

    @Scheduled(fixedDelayString = "${app.notifications.poll-interval:5000}")
    public void dispatch() {
        List<Long> dueIds = outboxRepository
                .findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                        List.of(NotificationStatus.PENDING, NotificationStatus.PROCESSING),
                        Instant.now())
                .stream()
                .map(message -> message.getId())
                .toList();
        dueIds.forEach(processor::process);
    }
}
