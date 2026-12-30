package com.repairshop.notification.service;

import com.repairshop.appointment.domain.Appointment;
import com.repairshop.appointment.repository.AppointmentRepository;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customerportal.service.CustomerPortalTokenService;
import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.repairjob.api.EstimateResponse;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.repairjob.service.EstimateService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;

@Service
public class NotificationMessageFactory {

    private final AppointmentRepository appointmentRepository;
    private final RepairJobRepository repairJobRepository;
    private final EstimateService estimateService;
    private final CustomerPortalTokenService tokenService;
    private final String portalBaseUrl;

    public NotificationMessageFactory(
            AppointmentRepository appointmentRepository,
            RepairJobRepository repairJobRepository,
            EstimateService estimateService,
            CustomerPortalTokenService tokenService,
            @Value("${app.customer-portal.base-url:http://localhost:5173/track/}") String portalBaseUrl) {
        this.appointmentRepository = appointmentRepository;
        this.repairJobRepository = repairJobRepository;
        this.estimateService = estimateService;
        this.tokenService = tokenService;
        this.portalBaseUrl = portalBaseUrl.endsWith("/") ? portalBaseUrl : portalBaseUrl + "/";
    }

    public NotificationDelivery create(NotificationOutboxMessage message) {
        return switch (message.getEventType()) {
            case APPOINTMENT_BOOKED -> appointmentBooked(message);
            case JOB_OPENED -> jobOpened(message);
            case STATUS_CHANGED -> statusChanged(message);
            case ESTIMATE_SENT -> estimateSent(message);
        };
    }

    private NotificationDelivery appointmentBooked(NotificationOutboxMessage message) {
        Appointment appointment = appointmentRepository.findById(message.getAppointmentId())
                .orElseThrow(() -> new PermanentNotificationException(
                        "The appointment was removed before notification delivery."));
        Customer customer = appointment.getCustomer();
        return delivery(
                customer,
                "Appointment confirmed",
                "Your appointment is scheduled for "
                        + DateTimeFormatter.ISO_INSTANT.format(appointment.getScheduledAt())
                        + " for your " + appointment.getVehicle().getMake() + " "
                        + appointment.getVehicle().getModel() + ".\n\n"
                        + "Reported concern: " + appointment.getConcern());
    }

    private NotificationDelivery jobOpened(NotificationOutboxMessage message) {
        RepairJob job = findJob(message.getRepairJobId());
        return jobDelivery(job, "Repair job opened",
                "Your vehicle has been checked in. Current status: "
                        + label(job.getStatus()) + ".\n\nReported concern: "
                        + job.getReportedSymptoms());
    }

    private NotificationDelivery statusChanged(NotificationOutboxMessage message) {
        RepairJob job = findJob(message.getRepairJobId());
        return jobDelivery(job, "Repair status update",
                "The repair status for your vehicle is now "
                        + label(RepairJobStatus.valueOf(message.getEventStatus())) + ".");
    }

    private NotificationDelivery estimateSent(NotificationOutboxMessage message) {
        RepairJob job = findJob(message.getRepairJobId());
        EstimateResponse estimate = estimateService.get(job.getId(), message.getEstimateId());
        return jobDelivery(job, "Repair estimate ready",
                "An estimate for your repair is ready for review. Total: "
                        + estimate.total().toPlainString() + ". Use the secure link below to review and respond.");
    }

    private NotificationDelivery jobDelivery(RepairJob job, String subject, String details) {
        String token = tokenService.issue(job.getId());
        return delivery(job.getCustomer(), subject,
                details + "\n\nView repair status and estimate:\n" + portalBaseUrl + token);
    }

    private NotificationDelivery delivery(Customer customer, String subject, String body) {
        if (customer.getEmail() == null || customer.getEmail().isBlank()) {
            throw new PermanentNotificationException(
                    "Add an email address to the customer record, then retry this notification.");
        }
        return new NotificationDelivery(customer.getEmail(), subject, body);
    }

    private RepairJob findJob(Long jobId) {
        return repairJobRepository.findById(jobId)
                .orElseThrow(() -> new PermanentNotificationException(
                        "The repair job was removed before notification delivery."));
    }

    private static String label(RepairJobStatus status) {
        return status.name().replace('_', ' ').toLowerCase();
    }
}
