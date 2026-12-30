package com.repairshop.staff.repository;

import com.repairshop.staff.domain.StaffRole;
import com.repairshop.staff.domain.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {

    Optional<StaffUser> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRoleAndEnabledTrue(StaffRole role);

    List<StaffUser> findAllByOrderByUsernameAsc();
}
