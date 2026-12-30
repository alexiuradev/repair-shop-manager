package com.repairshop.staff.service;

import com.repairshop.staff.api.StaffCreateRequest;
import com.repairshop.staff.domain.StaffRole;
import com.repairshop.staff.repository.StaffUserRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class OwnerAccountInitializer implements ApplicationRunner {

    private final StaffService staffService;
    private final StaffUserRepository staffUserRepository;
    private final Validator validator;
    private final String username;
    private final String password;

    public OwnerAccountInitializer(
            StaffService staffService,
            StaffUserRepository staffUserRepository,
            Validator validator,
            @Value("${shop.bootstrap-owner.username:}") String username,
            @Value("${shop.bootstrap-owner.password:}") String password) {
        this.staffService = staffService;
        this.staffUserRepository = staffUserRepository;
        this.validator = validator;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() && password.isBlank()) {
            if (staffUserRepository.countByRoleAndEnabledTrue(StaffRole.OWNER) == 0) {
                throw new IllegalStateException(
                        "Configure SHOP_OWNER_USERNAME and SHOP_OWNER_PASSWORD to create the first owner account.");
            }
            return;
        }
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalStateException("Both SHOP_OWNER_USERNAME and SHOP_OWNER_PASSWORD must be set.");
        }
        String normalizedUsername = StaffService.normalizeUsername(username);
        if (!staffUserRepository.existsByUsername(normalizedUsername)) {
            StaffCreateRequest request = new StaffCreateRequest(normalizedUsername, password, StaffRole.OWNER);
            Set<ConstraintViolation<StaffCreateRequest>> violations = validator.validate(request);
            if (!violations.isEmpty()) {
                throw new IllegalStateException("SHOP_OWNER_USERNAME or SHOP_OWNER_PASSWORD is invalid.");
            }
            staffService.create(request);
        }
    }
}
