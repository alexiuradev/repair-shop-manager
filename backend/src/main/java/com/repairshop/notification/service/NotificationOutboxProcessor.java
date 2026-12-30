package com.repairshop.notification.service;

import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.notification.domain.NotificationStatus;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class NotificationOutboxProcessor {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration PROCESSING_LEASE = Duration.ofMinutes(5);

    private final NotificationOutboxRepository outboxRepository;
    private final NotificationMessageFactory messageFactory;
    private final NotificationSender notificationSender;

    public NotificationOutboxProcessor(
            NotificationOutboxRepository outboxRepository,
            NotificationMessageFactory messageFactory,
            NotificationSender notificationSender) {
        this.outboxRepository = outboxRepository;
        this.messageFactory = messageFactory;
        this.notificationSender = notificationSender;
    }

    @Transactional
    public void process(Long id) {
        Instant now = Instant.now();
        int claimed = outboxRepository.claim(
                id,
                NotificationStatus.PENDING,
                NotificationStatus.PROCESSING,
                now,
                now.plus(PROCESSING_LEASE));
        if (claimed == 0) {
            return;
        }

        NotificationOutboxMessage message = outboxRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Claimed notification " + id + " was not found."));
        try {
            notificationSender.send(messageFactory.create(message));
            message.markSent(Instant.now());
        } catch (PermanentNotificationException exception) {
            message.markFailed(exception.getMessage(), true, Instant.now());
        } catch (RuntimeException exception) {
            boolean exhausted = message.getAttempts() >= MAX_ATTEMPTS;
            String error = "Delivery failed (" + exception.getClass().getSimpleName() + ").";
            message.markFailed(error, exhausted, nextAttempt(message.getAttempts()));
        }
    }

    private static Instant nextAttempt(int attempts) {
        long delayMinutes = Math.min(60, 1L << Math.min(attempts, 6));
        return Instant.now().plus(Duration.ofMinutes(delayMinutes));
    }
}
