package com.repairshop.repairjob.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EstimateCreateRequest(
        @NotEmpty @Size(max = 100) List<@Valid EstimateItemRequest> items) {
}
