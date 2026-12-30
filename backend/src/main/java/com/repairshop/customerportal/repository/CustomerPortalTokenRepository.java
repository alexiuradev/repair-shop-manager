package com.repairshop.customerportal.repository;

import com.repairshop.customerportal.domain.CustomerPortalToken;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Optional;

public interface CustomerPortalTokenRepository extends JpaRepository<CustomerPortalToken, Long> {

    Optional<CustomerPortalToken> findByTokenHashAndExpiresAtAfter(String tokenHash, Instant now);
}
