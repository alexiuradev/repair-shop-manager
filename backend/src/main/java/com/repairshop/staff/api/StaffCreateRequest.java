package com.repairshop.staff.api;

import com.repairshop.staff.domain.StaffRole;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record StaffCreateRequest(
        @NotBlank
        @Size(max = 50)
        @Pattern(regexp = "[A-Za-z0-9._-]+")
        String username,
        @NotBlank
        @Size(min = 12, max = 72)
        String password,
        @NotNull StaffRole role) {

    @AssertTrue(message = "Password must use at most 72 UTF-8 bytes.")
    public boolean isPasswordWithinEncoderLimit() {
        return password == null || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }
}
