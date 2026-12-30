package com.repairshop.customerportal.service;

import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customerportal.api.CustomerRepairStatusResponse;
import com.repairshop.repairjob.api.EstimateDecisionRequest;
import com.repairshop.repairjob.api.EstimateResponse;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.repairjob.service.EstimateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomerPortalService {

    private final CustomerPortalTokenService tokenService;
    private final RepairJobRepository repairJobRepository;
    private final EstimateService estimateService;

    public CustomerPortalService(
            CustomerPortalTokenService tokenService,
            RepairJobRepository repairJobRepository,
            EstimateService estimateService) {
        this.tokenService = tokenService;
        this.repairJobRepository = repairJobRepository;
        this.estimateService = estimateService;
    }

    @Transactional(readOnly = true)
    public CustomerRepairStatusResponse getStatus(String token) {
        return statusFor(tokenService.resolve(token));
    }

    @Transactional
    public CustomerRepairStatusResponse decide(String token, EstimateDecisionRequest request) {
        Long jobId = tokenService.resolve(token);
        List<EstimateResponse> estimates = estimateService.list(jobId);
        if (estimates.isEmpty()) {
            throw new ResourceNotFoundException("No estimate is available for this repair.");
        }
        EstimateResponse latestEstimate = estimates.get(estimates.size() - 1);
        estimateService.decide(jobId, latestEstimate.id(), request);
        return statusFor(jobId);
    }

    private CustomerRepairStatusResponse statusFor(Long jobId) {
        RepairJob job = repairJobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Repair job " + jobId + " was not found."));
        List<EstimateResponse> estimates = estimateService.list(jobId);
        EstimateResponse latestEstimate = estimates.isEmpty() ? null : estimates.get(estimates.size() - 1);
        return new CustomerRepairStatusResponse(
                job.getId(),
                job.getStatus(),
                job.getReportedSymptoms(),
                job.getVehicle().getMake(),
                job.getVehicle().getModel(),
                job.getVehicle().getModelYear(),
                job.getVehicle().getLicensePlate(),
                job.getUpdatedAt(),
                latestEstimate);
    }
}
