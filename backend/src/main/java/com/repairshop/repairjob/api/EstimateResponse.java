package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.EstimateStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record EstimateResponse(
        Long id,
        Long repairJobId,
        int version,
        EstimateStatus status,
        List<EstimateItemResponse> items,
        BigDecimal total,
        Instant createdAt,
        Instant sentAt,
        Instant decidedAt) {
}
