package com.repairshop.vehicle.api;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record VehicleRequest(
        @NotNull Long customerId,
        @Pattern(regexp = "(?i)^[A-HJ-NPR-Z0-9]{17}$", message = "VIN must contain 17 valid characters.")
        String vin,
        @NotBlank @Size(max = 20) String licensePlate,
        @NotBlank @Size(max = 80) String plateRegion,
        @NotBlank @Size(max = 100) String make,
        @NotBlank @Size(max = 100) String model,
        @Min(1886) @Max(2100) Integer modelYear) {
}
