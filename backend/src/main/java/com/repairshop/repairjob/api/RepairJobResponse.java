package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.RepairJobStatus;

import java.time.Instant;

public record RepairJobResponse(
        Long id,
        Long customerId,
        String customerName,
        Long vehicleId,
        String vehicleMake,
        String vehicleModel,
        Integer modelYear,
        String licensePlate,
        String plateRegion,
        RepairJobStatus status,
        String reportedSymptoms,
        String diagnostics,
        Instant createdAt,
        Instant updatedAt) {
}
