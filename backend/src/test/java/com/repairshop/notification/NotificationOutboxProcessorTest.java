package com.repairshop.notification;

import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.notification.domain.NotificationStatus;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import com.repairshop.notification.service.NotificationDelivery;
import com.repairshop.notification.service.NotificationMessageFactory;
import com.repairshop.notification.service.NotificationOutboxProcessor;
import com.repairshop.notification.service.NotificationSender;
import com.repairshop.notification.service.PermanentNotificationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationOutboxProcessorTest {

    @Mock
    private NotificationOutboxRepository outboxRepository;

    @Mock
    private NotificationMessageFactory messageFactory;

    @Mock
    private NotificationSender notificationSender;

    private NotificationOutboxProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new NotificationOutboxProcessor(outboxRepository, messageFactory, notificationSender);
    }

    @Test
    void retriesTemporaryDeliveryFailuresAndStoresSafeErrorDetails() {
        NotificationOutboxMessage message = pendingMessage();
        when(outboxRepository.claim(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.PROCESSING),
                any(Instant.class),
                any(Instant.class))).thenReturn(1);
        when(outboxRepository.findById(1L)).thenReturn(Optional.of(message));
        when(messageFactory.create(message)).thenReturn(
                new NotificationDelivery("customer@example.com", "Update", "Details"));
        doThrow(new IllegalStateException("smtp credentials must not be stored"))
                .when(notificationSender).send(any(NotificationDelivery.class));

        processor.process(1L);

        assertThat(message.getStatus()).isEqualTo(NotificationStatus.PENDING);
        assertThat(message.getLastError()).isEqualTo("Delivery failed (IllegalStateException).");
        assertThat(message.getNextAttemptAt()).isAfter(Instant.now());
        verify(notificationSender).send(any(NotificationDelivery.class));
    }

    @Test
    void marksMissingCustomerEmailAsImmediatelyFailed() {
        NotificationOutboxMessage message = pendingMessage();
        when(outboxRepository.claim(
                eq(1L),
                eq(NotificationStatus.PENDING),
                eq(NotificationStatus.PROCESSING),
                any(Instant.class),
                any(Instant.class))).thenReturn(1);
        when(outboxRepository.findById(1L)).thenReturn(Optional.of(message));
        when(messageFactory.create(message)).thenThrow(new PermanentNotificationException(
                "Add an email address to the customer record, then retry this notification."));

        processor.process(1L);

        assertThat(message.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(message.getLastError()).contains("Add an email address");
    }

    private static NotificationOutboxMessage pendingMessage() {
        return new NotificationOutboxMessage(
                "repair-job:1:opened", NotificationEventType.JOB_OPENED, null, 1L, null, null);
    }
}
