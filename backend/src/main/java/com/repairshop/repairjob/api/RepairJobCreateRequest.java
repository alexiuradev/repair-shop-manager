package com.repairshop.repairjob.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RepairJobCreateRequest(
        @NotNull Long customerId,
        @NotNull Long vehicleId,
        @NotBlank @Size(max = 2000) String reportedSymptoms) {
}
