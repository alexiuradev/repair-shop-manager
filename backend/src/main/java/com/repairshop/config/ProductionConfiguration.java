package com.repairshop.config;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.net.URI;

@Configuration
@Profile("prod")
public class ProductionConfiguration {

    private final String customerPortalBaseUrl;

    public ProductionConfiguration(
            @Value("${app.customer-portal.base-url}") String customerPortalBaseUrl) {
        this.customerPortalBaseUrl = customerPortalBaseUrl;
    }

    @PostConstruct
    void validateCustomerPortalUrl() {
        URI uri = URI.create(customerPortalBaseUrl);
        if (!"https".equalsIgnoreCase(uri.getScheme())
                || uri.getHost() == null
                || !uri.getPath().endsWith("/track/")) {
            throw new IllegalStateException(
                    "CUSTOMER_PORTAL_BASE_URL must be an HTTPS URL ending in /track/.");
        }
    }
}
