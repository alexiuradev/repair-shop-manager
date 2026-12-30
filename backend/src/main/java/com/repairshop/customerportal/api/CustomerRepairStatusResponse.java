package com.repairshop.customerportal.api;

import com.repairshop.repairjob.api.EstimateResponse;
import com.repairshop.repairjob.domain.RepairJobStatus;

import java.time.Instant;

public record CustomerRepairStatusResponse(
        Long jobId,
        RepairJobStatus status,
        String reportedSymptoms,
        String vehicleMake,
        String vehicleModel,
        Integer modelYear,
        String licensePlate,
        Instant updatedAt,
        EstimateResponse latestEstimate) {
}
