package com.repairshop.repairjob.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "estimates")
public class Estimate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repair_job_id", nullable = false)
    private RepairJob repairJob;

    @Column(nullable = false)
    private int version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private EstimateStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @OneToMany(mappedBy = "estimate", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<EstimateItem> items = new ArrayList<>();

    protected Estimate() {
    }

    public Estimate(RepairJob repairJob, int version) {
        this.repairJob = repairJob;
        this.version = version;
        this.status = EstimateStatus.DRAFT;
    }

    public Long getId() {
        return id;
    }

    public RepairJob getRepairJob() {
        return repairJob;
    }

    public int getVersion() {
        return version;
    }

    public EstimateStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public List<EstimateItem> getItems() {
        return List.copyOf(items);
    }

    public void addItem(EstimateItemType type, String description, java.math.BigDecimal quantity,
                        java.math.BigDecimal unitPrice) {
        items.add(new EstimateItem(this, type, description, quantity, unitPrice));
    }

    public void markSent(Instant sentAt) {
        this.status = EstimateStatus.SENT;
        this.sentAt = sentAt;
    }

    public void recordDecision(EstimateDecision decision, Instant decidedAt) {
        this.status = decision == EstimateDecision.APPROVE ? EstimateStatus.APPROVED : EstimateStatus.DECLINED;
        this.decidedAt = decidedAt;
    }

    public void supersede() {
        this.status = EstimateStatus.SUPERSEDED;
    }
}
