package com.repairshop.appointment.service;

import com.repairshop.appointment.api.AppointmentCreateRequest;
import com.repairshop.appointment.api.AppointmentResponse;
import com.repairshop.appointment.domain.Appointment;
import com.repairshop.appointment.domain.AppointmentStatus;
import com.repairshop.appointment.repository.AppointmentRepository;
import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.notification.domain.NotificationEventType;
import com.repairshop.notification.service.NotificationOutboxService;
import com.repairshop.repairjob.api.RepairJobCreateRequest;
import com.repairshop.repairjob.service.RepairJobService;
import com.repairshop.vehicle.domain.Vehicle;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final RepairJobService repairJobService;
    private final NotificationOutboxService notificationOutboxService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            RepairJobService repairJobService,
            NotificationOutboxService notificationOutboxService) {
        this.appointmentRepository = appointmentRepository;
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.repairJobService = repairJobService;
        this.notificationOutboxService = notificationOutboxService;
    }

    public AppointmentResponse create(AppointmentCreateRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer " + request.customerId() + " was not found."));
        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Vehicle " + request.vehicleId() + " was not found."));
        if (!vehicle.getCustomer().getId().equals(customer.getId())) {
            throw new ConflictException("The selected vehicle does not belong to the selected customer.");
        }

        Appointment appointment = new Appointment(
                customer,
                vehicle,
                request.scheduledAt(),
                request.concern().trim());
        Appointment saved = appointmentRepository.save(appointment);
        notificationOutboxService.enqueue(
                "appointment:" + saved.getId() + ":booked",
                NotificationEventType.APPOINTMENT_BOOKED,
                saved.getId(),
                null,
                null,
                null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> search(
            Instant from,
            Instant to,
            AppointmentStatus status,
            Pageable pageable) {
        if (to.isBefore(from)) {
            throw new ConflictException("The appointment range end must not be before its start.");
        }
        return appointmentRepository.search(from, to, status, pageable)
                .map(AppointmentService::toResponse);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(Long id) {
        return toResponse(findAppointment(id));
    }

    public AppointmentResponse changeStatus(Long id, AppointmentStatus nextStatus) {
        Appointment appointment = findAppointment(id);
        AppointmentStatus currentStatus = appointment.getStatus();
        if (currentStatus == nextStatus) {
            return toResponse(appointment);
        }
        if (currentStatus != AppointmentStatus.BOOKED) {
            throw new ConflictException(
                    "Appointment cannot transition from " + currentStatus + " to " + nextStatus + ".");
        }

        if (nextStatus == AppointmentStatus.CHECKED_IN) {
            var job = repairJobService.create(new RepairJobCreateRequest(
                    appointment.getCustomer().getId(),
                    appointment.getVehicle().getId(),
                    appointment.getConcern()));
            appointment.checkIn(job.id());
        } else if (nextStatus == AppointmentStatus.CANCELLED || nextStatus == AppointmentStatus.NO_SHOW) {
            appointment.setStatus(nextStatus);
        } else {
            throw new ConflictException("Appointment cannot transition from BOOKED to " + nextStatus + ".");
        }
        return toResponse(appointmentRepository.save(appointment));
    }

    private Appointment findAppointment(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment " + id + " was not found."));
    }

    private static AppointmentResponse toResponse(Appointment appointment) {
        return new AppointmentResponse(
                appointment.getId(),
                appointment.getCustomer().getId(),
                appointment.getCustomer().getFullName(),
                appointment.getVehicle().getId(),
                appointment.getVehicle().getMake(),
                appointment.getVehicle().getModel(),
                appointment.getVehicle().getModelYear(),
                appointment.getVehicle().getLicensePlate(),
                appointment.getScheduledAt(),
                appointment.getConcern(),
                appointment.getStatus(),
                appointment.getRepairJobId(),
                appointment.getCreatedAt(),
                appointment.getUpdatedAt());
    }
}
