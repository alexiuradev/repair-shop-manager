package com.repairshop.customerportal.api;

import com.repairshop.repairjob.api.EstimateDecisionRequest;
import com.repairshop.customerportal.service.CustomerPortalService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customer-portal")
public class CustomerPortalController {

    private final CustomerPortalService customerPortalService;

    public CustomerPortalController(CustomerPortalService customerPortalService) {
        this.customerPortalService = customerPortalService;
    }

    @GetMapping("/{token}")
    public CustomerRepairStatusResponse getStatus(@PathVariable String token) {
        return customerPortalService.getStatus(token);
    }

    @PostMapping("/{token}/decision")
    public CustomerRepairStatusResponse decide(
            @PathVariable String token,
            @Valid @RequestBody EstimateDecisionRequest request) {
        return customerPortalService.decide(token, request);
    }
}
