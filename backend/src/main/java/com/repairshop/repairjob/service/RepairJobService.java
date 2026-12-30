package com.repairshop.repairjob.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.service.NotificationOutboxService;
import com.repairshop.repairjob.api.RepairJobCreateRequest;
import com.repairshop.repairjob.api.RepairJobNotesRequest;
import com.repairshop.repairjob.api.RepairJobResponse;
import com.repairshop.repairjob.domain.Estimate;
import com.repairshop.repairjob.domain.EstimateStatus;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.repairjob.repository.EstimateRepository;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.vehicle.domain.Vehicle;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class RepairJobService {

    private final RepairJobRepository repairJobRepository;
    private final EstimateRepository estimateRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final NotificationOutboxService notificationOutboxService;

    public RepairJobService(
            RepairJobRepository repairJobRepository,
            EstimateRepository estimateRepository,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            NotificationOutboxService notificationOutboxService) {
        this.repairJobRepository = repairJobRepository;
        this.estimateRepository = estimateRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.notificationOutboxService = notificationOutboxService;
    }

    public RepairJobResponse create(RepairJobCreateRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer " + request.customerId() + " was not found."));
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle " + request.vehicleId() + " was not found."));
        if (!vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new ConflictException("The selected vehicle does not belong to the selected customer.");
        }

        RepairJob job = new RepairJob(customer, vehicle, request.reportedSymptoms().trim());
        RepairJob saved = repairJobRepository.save(job);
        notificationOutboxService.enqueue(
                "repair-job:" + saved.getId() + ":opened",
                NotificationEventType.JOB_OPENED,
                null,
                saved.getId(),
                null,
                null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<RepairJobResponse> search(
            RepairJobStatus status, Long customerId, Long vehicleId, String search, Pageable pageable) {
        if (customerId != null && !customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer " + customerId + " was not found.");
        }
        if (vehicleId != null && !vehicleRepository.existsById(vehicleId)) {
            throw new ResourceNotFoundException("Vehicle " + vehicleId + " was not found.");
        }
        return repairJobRepository.search(status, customerId, vehicleId, normalizeSearch(search), pageable)
                .map(RepairJobService::toResponse);
    }

    @Transactional(readOnly = true)
    public RepairJobResponse get(Long id) {
        return toResponse(findJob(id));
    }

    public RepairJobResponse updateNotes(Long id, RepairJobNotesRequest request) {
        RepairJob job = findJob(id);
        if (job.getStatus() != RepairJobStatus.INTAKE && job.getStatus() != RepairJobStatus.DIAGNOSING) {
            throw new ConflictException("Repair notes can only be changed during intake or diagnosis.");
        }
        job.updateNotes(request.reportedSymptoms().trim(), normalizeOptional(request.diagnostics()));
        return toResponse(repairJobRepository.save(job));
    }

    public RepairJobResponse changeStatus(Long id, RepairJobStatus nextStatus) {
        RepairJob job = findJob(id);
        RepairJobStatus currentStatus = job.getStatus();
        boolean allowed = switch (currentStatus) {
            case INTAKE -> nextStatus == RepairJobStatus.DIAGNOSING || nextStatus == RepairJobStatus.CANCELLED;
            case DIAGNOSING, AWAITING_APPROVAL -> nextStatus == RepairJobStatus.CANCELLED;
            case APPROVED -> nextStatus == RepairJobStatus.IN_PROGRESS || nextStatus == RepairJobStatus.CANCELLED;
            case IN_PROGRESS -> nextStatus == RepairJobStatus.READY_FOR_PICKUP;
            case READY_FOR_PICKUP -> nextStatus == RepairJobStatus.IN_PROGRESS
                    || nextStatus == RepairJobStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed || !currentStatus.canTransitionTo(nextStatus)) {
            throw new ConflictException(
                    "Repair job cannot transition from " + currentStatus + " to " + nextStatus + ".");
        }

        if (nextStatus == RepairJobStatus.CANCELLED) {
            supersedeLatestUnfinishedEstimate(job.getId());
        }
        job.transitionTo(nextStatus);
        RepairJob saved = repairJobRepository.save(job);
        notificationOutboxService.enqueue(
                "repair-job:" + saved.getId() + ":status:" + UUID.randomUUID(),
                NotificationEventType.STATUS_CHANGED,
                null,
                saved.getId(),
                null,
                nextStatus.name());
        return toResponse(saved);
    }

    private RepairJob findJob(Long id) {
        return repairJobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Repair job " + id + " was not found."));
    }

    private void supersedeLatestUnfinishedEstimate(Long jobId) {
        estimateRepository.findTopByRepairJobIdOrderByVersionDesc(jobId)
                .filter(estimate -> estimate.getStatus() == EstimateStatus.DRAFT
                        || estimate.getStatus() == EstimateStatus.SENT)
                .ifPresent(Estimate::supersede);
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalizeSearch(String search) {
        return search == null || search.isBlank() ? "" : search.trim();
    }

    private static RepairJobResponse toResponse(RepairJob job) {
        return new RepairJobResponse(
                job.getId(),
                job.getCustomer().getId(),
                job.getCustomer().getFullName(),
                job.getVehicle().getId(),
                job.getVehicle().getMake(),
                job.getVehicle().getModel(),
                job.getVehicle().getModelYear(),
                job.getVehicle().getLicensePlate(),
                job.getVehicle().getPlateRegion(),
                job.getStatus(),
                job.getReportedSymptoms(),
                job.getDiagnostics(),
                job.getCreatedAt(),
                job.getUpdatedAt());
    }
}
