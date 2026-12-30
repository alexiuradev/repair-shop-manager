package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.RepairJobStatus;
import jakarta.validation.constraints.NotNull;

public record RepairJobStatusRequest(@NotNull RepairJobStatus status) {
}
