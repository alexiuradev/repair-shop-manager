package com.repairshop.repairjob.domain;

import com.repairshop.customer.domain.Customer;
import com.repairshop.vehicle.domain.Vehicle;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "repair_jobs")
public class RepairJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @Column(name = "reported_symptoms", nullable = false, length = 2000)
    private String reportedSymptoms;

    @Column(length = 5000)
    private String diagnostics;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RepairJobStatus status;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected RepairJob() {
    }

    public RepairJob(Customer customer, Vehicle vehicle, String reportedSymptoms) {
        this.customer = customer;
        this.vehicle = vehicle;
        this.reportedSymptoms = reportedSymptoms;
        this.status = RepairJobStatus.INTAKE;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public String getReportedSymptoms() {
        return reportedSymptoms;
    }

    public String getDiagnostics() {
        return diagnostics;
    }

    public RepairJobStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateNotes(String reportedSymptoms, String diagnostics) {
        this.reportedSymptoms = reportedSymptoms;
        this.diagnostics = diagnostics;
    }

    public void transitionTo(RepairJobStatus status) {
        this.status = status;
    }
}
