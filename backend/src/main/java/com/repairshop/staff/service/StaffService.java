package com.repairshop.staff.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.staff.api.StaffCreateRequest;
import com.repairshop.staff.api.StaffResponse;
import com.repairshop.staff.domain.StaffRole;
import com.repairshop.staff.domain.StaffUser;
import com.repairshop.staff.repository.StaffUserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class StaffService {

    private final StaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;

    public StaffService(StaffUserRepository staffUserRepository, PasswordEncoder passwordEncoder) {
        this.staffUserRepository = staffUserRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<StaffResponse> list() {
        return staffUserRepository.findAllByOrderByUsernameAsc().stream()
                .map(StaffService::toResponse)
                .toList();
    }

    @Transactional
    public StaffResponse create(StaffCreateRequest request) {
        String username = normalizeUsername(request.username());
        if (staffUserRepository.existsByUsername(username)) {
            throw new ConflictException("A staff account with this username already exists.");
        }
        StaffUser staffUser = new StaffUser(
                username,
                passwordEncoder.encode(request.password()),
                request.role());
        return toResponse(staffUserRepository.save(staffUser));
    }

    @Transactional
    public StaffResponse setEnabled(Long id, boolean enabled) {
        StaffUser staffUser = staffUserRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Staff account " + id + " was not found."));
        if (!enabled && staffUser.isEnabled() && staffUser.getRole() == StaffRole.OWNER
                && staffUserRepository.countByRoleAndEnabledTrue(StaffRole.OWNER) == 1) {
            throw new ConflictException("The last active owner account cannot be disabled.");
        }
        staffUser.setEnabled(enabled);
        return toResponse(staffUserRepository.save(staffUser));
    }

    public static String normalizeUsername(String username) {
        return username.trim().toLowerCase(Locale.ROOT);
    }

    private static StaffResponse toResponse(StaffUser staffUser) {
        return new StaffResponse(
                staffUser.getId(),
                staffUser.getUsername(),
                staffUser.getRole(),
                staffUser.isEnabled(),
                staffUser.getCreatedAt());
    }
}
