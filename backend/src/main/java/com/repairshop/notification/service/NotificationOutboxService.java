package com.repairshop.notification.service;

import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationOutboxService {

    private final NotificationOutboxRepository outboxRepository;

    public NotificationOutboxService(NotificationOutboxRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Transactional
    public void enqueue(
            String eventKey,
            NotificationEventType eventType,
            Long appointmentId,
            Long repairJobId,
            Long estimateId,
            String eventStatus) {
        if (!outboxRepository.existsByEventKey(eventKey)) {
            outboxRepository.save(new NotificationOutboxMessage(
                    eventKey, eventType, appointmentId, repairJobId, estimateId, eventStatus));
        }
    }
}
