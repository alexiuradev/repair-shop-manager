package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.EstimateDecision;
import jakarta.validation.constraints.NotNull;

public record EstimateDecisionRequest(@NotNull EstimateDecision decision) {
}
