package com.repairshop.appointment.api;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record AppointmentCreateRequest(
        @NotNull @Positive Long customerId,
        @NotNull @Positive Long vehicleId,
        @NotNull @Future Instant scheduledAt,
        @NotBlank @Size(max = 2000) String concern) {
}
