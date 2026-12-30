package com.repairshop.repairjob.api;

import com.repairshop.repairjob.domain.EstimateItemType;

import java.math.BigDecimal;

public record EstimateItemResponse(
        EstimateItemType type,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal) {
}
