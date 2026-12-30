package com.repairshop.staff.api;

import com.repairshop.staff.domain.StaffRole;

import java.time.Instant;

public record StaffResponse(
        Long id,
        String username,
        StaffRole role,
        boolean enabled,
        Instant createdAt) {
}
