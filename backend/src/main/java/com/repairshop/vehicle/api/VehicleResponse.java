package com.repairshop.vehicle.api;

public record VehicleResponse(
        Long id,
        Long customerId,
        String customerName,
        String vin,
        String licensePlate,
        String plateRegion,
        String make,
        String model,
        Integer modelYear) {
}
