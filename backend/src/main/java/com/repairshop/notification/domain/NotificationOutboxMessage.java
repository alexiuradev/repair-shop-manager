package com.repairshop.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "notification_outbox")
public class NotificationOutboxMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_key", nullable = false, unique = true, length = 220)
    private String eventKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 32)
    private NotificationEventType eventType;

    @Column(name = "appointment_id")
    private Long appointmentId;

    @Column(name = "repair_job_id")
    private Long repairJobId;

    @Column(name = "estimate_id")
    private Long estimateId;

    @Column(name = "event_status", length = 32)
    private String eventStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    protected NotificationOutboxMessage() {
    }

    public NotificationOutboxMessage(
            String eventKey,
            NotificationEventType eventType,
            Long appointmentId,
            Long repairJobId,
            Long estimateId,
            String eventStatus) {
        this.eventKey = eventKey;
        this.eventType = eventType;
        this.appointmentId = appointmentId;
        this.repairJobId = repairJobId;
        this.estimateId = estimateId;
        this.eventStatus = eventStatus;
    }

    public Long getId() {
        return id;
    }

    public String getEventKey() {
        return eventKey;
    }

    public NotificationEventType getEventType() {
        return eventType;
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Long getRepairJobId() {
        return repairJobId;
    }

    public Long getEstimateId() {
        return estimateId;
    }

    public String getEventStatus() {
        return eventStatus;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public void markSent(Instant sentAt) {
        status = NotificationStatus.SENT;
        this.sentAt = sentAt;
        lastError = null;
    }

    public void markFailed(String error, boolean exhausted, Instant nextAttemptAt) {
        status = exhausted ? NotificationStatus.FAILED : NotificationStatus.PENDING;
        lastError = error;
        this.nextAttemptAt = nextAttemptAt;
    }

    public void markPending(String error) {
        status = NotificationStatus.PENDING;
        lastError = error;
    }

    public void retryNow() {
        if (status != NotificationStatus.FAILED) {
            throw new IllegalStateException("Only failed notifications can be retried.");
        }
        status = NotificationStatus.PENDING;
        attempts = 0;
        lastError = null;
        nextAttemptAt = Instant.now();
    }
}
