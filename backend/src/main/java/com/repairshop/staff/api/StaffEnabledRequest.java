package com.repairshop.staff.api;

import jakarta.validation.constraints.NotNull;

public record StaffEnabledRequest(@NotNull Boolean enabled) {
}
