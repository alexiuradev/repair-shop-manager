package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.RepairJobStatus;

import java.time.Instant;

public record RepairJobResponse(
        Long id,
        Long customerId,
        Long vehicleId,
        RepairJobStatus status,
        String reportedSymptoms,
        String diagnostics,
        Instant createdAt,
        Instant updatedAt) {
}
