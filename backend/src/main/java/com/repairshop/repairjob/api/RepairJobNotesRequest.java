package com.repairshop.repairjob.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RepairJobNotesRequest(
        @NotBlank @Size(max = 2000) String reportedSymptoms,
        @Size(max = 5000) String diagnostics) {
}
