package com.repairshop.customerportal.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "customer_portal_tokens")
public class CustomerPortalToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "token_hash", nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(name = "repair_job_id", nullable = false)
    private Long repairJobId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected CustomerPortalToken() {
    }

    public CustomerPortalToken(String tokenHash, Long repairJobId, Instant expiresAt) {
        this.tokenHash = tokenHash;
        this.repairJobId = repairJobId;
        this.expiresAt = expiresAt;
    }

    public Long getRepairJobId() {
        return repairJobId;
    }
}
