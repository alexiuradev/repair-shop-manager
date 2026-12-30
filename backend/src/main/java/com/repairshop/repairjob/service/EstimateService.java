package com.repairshop.repairjob.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.repairjob.api.EstimateCreateRequest;
import com.repairshop.repairjob.api.EstimateDecisionRequest;
import com.repairshop.repairjob.api.EstimateItemResponse;
import com.repairshop.repairjob.api.EstimateResponse;
import com.repairshop.repairjob.domain.Estimate;
import com.repairshop.repairjob.domain.EstimateDecision;
import com.repairshop.repairjob.domain.EstimateItem;
import com.repairshop.repairjob.domain.EstimateStatus;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.service.NotificationOutboxService;
import com.repairshop.repairjob.repository.EstimateRepository;
import com.repairshop.repairjob.repository.RepairJobRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class EstimateService {

    private final RepairJobRepository repairJobRepository;
    private final EstimateRepository estimateRepository;
    private final NotificationOutboxService notificationOutboxService;

    public EstimateService(
            RepairJobRepository repairJobRepository,
            EstimateRepository estimateRepository,
            NotificationOutboxService notificationOutboxService) {
        this.repairJobRepository = repairJobRepository;
        this.estimateRepository = estimateRepository;
        this.notificationOutboxService = notificationOutboxService;
    }

    public EstimateResponse create(Long jobId, EstimateCreateRequest request) {
        RepairJob job = findJob(jobId);
        if (job.getStatus() != RepairJobStatus.DIAGNOSING
                && job.getStatus() != RepairJobStatus.AWAITING_APPROVAL) {
            throw new ConflictException("Estimates can only be created during diagnosis or approval.");
        }

        Estimate previous = estimateRepository.findTopByRepairJobIdOrderByVersionDesc(jobId).orElse(null);
        if (previous != null) {
            if (previous.getStatus() == EstimateStatus.DRAFT) {
                throw new ConflictException("The current draft estimate must be sent or superseded first.");
            }
            if (previous.getStatus() == EstimateStatus.APPROVED) {
                throw new ConflictException("An approved estimate cannot be revised.");
            }
            if (previous.getStatus() == EstimateStatus.SENT) {
                previous.supersede();
                transition(job, RepairJobStatus.DIAGNOSING);
            }
        }

        int nextVersion = previous == null ? 1 : previous.getVersion() + 1;
        Estimate estimate = new Estimate(job, nextVersion);
        request.items().forEach(item -> estimate.addItem(
                item.type(),
                item.description().trim(),
                item.quantity(),
                item.unitPrice()));
        return toResponse(estimateRepository.save(estimate));
    }

    @Transactional(readOnly = true)
    public List<EstimateResponse> list(Long jobId) {
        findJob(jobId);
        return estimateRepository.findAllByRepairJobIdOrderByVersionAsc(jobId).stream()
                .map(EstimateService::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EstimateResponse get(Long jobId, Long estimateId) {
        findJob(jobId);
        return toResponse(findEstimate(jobId, estimateId));
    }

    public EstimateResponse send(Long jobId, Long estimateId) {
        RepairJob job = findJob(jobId);
        Estimate estimate = findEstimate(jobId, estimateId);
        ensureLatestEstimate(jobId, estimate);
        if (job.getStatus() != RepairJobStatus.DIAGNOSING || estimate.getStatus() != EstimateStatus.DRAFT) {
            throw new ConflictException("Only the current draft can be sent while the job is being diagnosed.");
        }

        estimate.markSent(Instant.now());
        transition(job, RepairJobStatus.AWAITING_APPROVAL);
        Estimate sentEstimate = estimateRepository.save(estimate);
        notificationOutboxService.enqueue(
                "estimate:" + sentEstimate.getId() + ":sent",
                NotificationEventType.ESTIMATE_SENT,
                null,
                job.getId(),
                sentEstimate.getId(),
                null);
        return toResponse(sentEstimate);
    }

    public EstimateResponse decide(Long jobId, Long estimateId, EstimateDecisionRequest request) {
        RepairJob job = findJob(jobId);
        Estimate estimate = findEstimate(jobId, estimateId);
        ensureLatestEstimate(jobId, estimate);
        if (job.getStatus() != RepairJobStatus.AWAITING_APPROVAL || estimate.getStatus() != EstimateStatus.SENT) {
            throw new ConflictException("Only the current sent estimate can be approved or declined.");
        }

        EstimateDecision decision = request.decision();
        estimate.recordDecision(decision, Instant.now());
        transition(job, decision == EstimateDecision.APPROVE
                ? RepairJobStatus.APPROVED
                : RepairJobStatus.DIAGNOSING);
        return toResponse(estimateRepository.save(estimate));
    }

    private RepairJob findJob(Long jobId) {
        return repairJobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Repair job " + jobId + " was not found."));
    }

    private Estimate findEstimate(Long jobId, Long estimateId) {
        return estimateRepository.findByIdAndRepairJobId(estimateId, jobId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Estimate " + estimateId + " was not found for repair job " + jobId + "."));
    }

    private void ensureLatestEstimate(Long jobId, Estimate estimate) {
        Estimate latest = estimateRepository.findTopByRepairJobIdOrderByVersionDesc(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("No estimate exists for repair job " + jobId + "."));
        if (!latest.getId().equals(estimate.getId())) {
            throw new ConflictException("Only the latest estimate can be sent or decided.");
        }
    }

    private static void transition(RepairJob job, RepairJobStatus nextStatus) {
        if (!job.getStatus().canTransitionTo(nextStatus)) {
            throw new ConflictException(
                    "Repair job cannot transition from " + job.getStatus() + " to " + nextStatus + ".");
        }
        job.transitionTo(nextStatus);
    }

    private static EstimateResponse toResponse(Estimate estimate) {
        List<EstimateItemResponse> items = estimate.getItems().stream()
                .map(EstimateService::toResponse)
                .toList();
        BigDecimal total = items.stream()
                .map(EstimateItemResponse::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        return new EstimateResponse(
                estimate.getId(),
                estimate.getRepairJob().getId(),
                estimate.getVersion(),
                estimate.getStatus(),
                items,
                total,
                estimate.getCreatedAt(),
                estimate.getSentAt(),
                estimate.getDecidedAt());
    }

    private static EstimateItemResponse toResponse(EstimateItem item) {
        BigDecimal lineTotal = item.getQuantity()
                .multiply(item.getUnitPrice())
                .setScale(2, RoundingMode.HALF_UP);
        return new EstimateItemResponse(
                item.getType(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                lineTotal);
    }
}
