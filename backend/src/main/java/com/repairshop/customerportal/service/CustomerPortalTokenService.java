package com.repairshop.customerportal.service;

import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customerportal.domain.CustomerPortalToken;
import com.repairshop.customerportal.repository.CustomerPortalTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class CustomerPortalTokenService {

    private final CustomerPortalTokenRepository tokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public CustomerPortalTokenService(CustomerPortalTokenRepository tokenRepository) {
        this.tokenRepository = tokenRepository;
    }

    @Transactional
    public String issue(Long repairJobId) {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(new CustomerPortalToken(
                hash(rawToken),
                repairJobId,
                Instant.now().plus(30, ChronoUnit.DAYS)));
        return rawToken;
    }

    @Transactional(readOnly = true)
    public Long resolve(String rawToken) {
        if (rawToken == null || rawToken.length() != 43) {
            throw invalidToken();
        }
        return tokenRepository.findByTokenHashAndExpiresAtAfter(hash(rawToken), Instant.now())
                .map(CustomerPortalToken::getRepairJobId)
                .orElseThrow(CustomerPortalTokenService::invalidToken);
    }

    private static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }

    private static ResourceNotFoundException invalidToken() {
        return new ResourceNotFoundException("The customer tracking link is invalid or expired.");
    }
}
