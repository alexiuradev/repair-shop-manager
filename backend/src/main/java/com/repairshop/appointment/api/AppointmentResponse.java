package com.repairshop.appointment.api;

import com.repairshop.appointment.domain.AppointmentStatus;

import java.time.Instant;

public record AppointmentResponse(
        Long id,
        Long customerId,
        String customerName,
        Long vehicleId,
        String vehicleMake,
        String vehicleModel,
        Integer modelYear,
        String licensePlate,
        Instant scheduledAt,
        String concern,
        AppointmentStatus status,
        Long repairJobId,
        Instant createdAt,
        Instant updatedAt) {
}
