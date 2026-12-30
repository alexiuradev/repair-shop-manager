package com.repairshop.staff.service;

import com.repairshop.staff.domain.StaffUser;
import com.repairshop.staff.repository.StaffUserRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class StaffUserDetailsService implements UserDetailsService {

    private final StaffUserRepository staffUserRepository;

    public StaffUserDetailsService(StaffUserRepository staffUserRepository) {
        this.staffUserRepository = staffUserRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        StaffUser staffUser = staffUserRepository.findByUsername(StaffService.normalizeUsername(username))
                .orElseThrow(() -> new UsernameNotFoundException("Staff account was not found."));
        return User.withUsername(staffUser.getUsername())
                .password(staffUser.getPasswordHash())
                .roles(staffUser.getRole().name())
                .disabled(!staffUser.isEnabled())
                .build();
    }
}
