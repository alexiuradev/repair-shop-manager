package com.repairshop.notification.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.notification.api.NotificationResponse;
import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.notification.domain.NotificationStatus;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationAdminService {

    private final NotificationOutboxRepository outboxRepository;

    public NotificationAdminService(NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(NotificationStatus status, Pageable pageable) {
        Page<NotificationOutboxMessage> messages = status == null
                ? outboxRepository.findAll(pageable)
                : outboxRepository.findAllByStatus(status, pageable);
        return messages.map(NotificationAdminService::toResponse);
    }

    @Transactional
    public NotificationResponse retry(Long id) {
        NotificationOutboxMessage message = outboxRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification " + id + " was not found."));
        if (message.getStatus() != NotificationStatus.FAILED) {
            throw new ConflictException("Only failed notifications can be retried.");
        }
        message.retryNow();
        return toResponse(message);
    }

    private static NotificationResponse toResponse(NotificationOutboxMessage message) {
        return new NotificationResponse(
                message.getId(),
                message.getEventType(),
                message.getStatus(),
                message.getAttempts(),
                message.getNextAttemptAt(),
                message.getLastError(),
                message.getCreatedAt(),
                message.getSentAt());
    }
}
