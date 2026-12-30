package com.repairshop.staff.api;

import com.repairshop.staff.domain.StaffRole;

public record StaffSessionResponse(String username, StaffRole role) {
}
