package com.repairshop.demo;

import com.repairshop.appointment.api.AppointmentCreateRequest;
import com.repairshop.appointment.service.AppointmentService;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.repairjob.api.EstimateCreateRequest;
import com.repairshop.repairjob.api.EstimateItemRequest;
import com.repairshop.repairjob.domain.EstimateItemType;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.repairjob.service.EstimateService;
import com.repairshop.vehicle.domain.Vehicle;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Profile("demo")
public class DemoDataService {

    private static final String FIRST_DEMO_EMAIL = "jamie.lee@example.com";

    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;
    private final RepairJobRepository repairJobRepository;
    private final EstimateService estimateService;
    private final AppointmentService appointmentService;

    public DemoDataService(
            CustomerRepository customerRepository,
            VehicleRepository vehicleRepository,
            RepairJobRepository repairJobRepository,
            EstimateService estimateService,
            AppointmentService appointmentService) {
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
        this.repairJobRepository = repairJobRepository;
        this.estimateService = estimateService;
        this.appointmentService = appointmentService;
    }

    @Transactional
    public void seed() {
        if (customerRepository.existsByEmailIgnoreCase(FIRST_DEMO_EMAIL)) {
            return;
        }

        Customer jamie = customerRepository.save(new Customer(
                "Jamie Lee", FIRST_DEMO_EMAIL, "555-0101"));
        Customer sam = customerRepository.save(new Customer(
                "Sam Rivera", "sam.rivera@example.com", "555-0102"));
        Customer morgan = customerRepository.save(new Customer(
                "Morgan Patel", "morgan.patel@example.com", "555-0103"));
        Customer taylor = customerRepository.save(new Customer(
                "Taylor Nguyen", "taylor.nguyen@example.com", "555-0104"));

        Vehicle toyota = vehicleRepository.save(vehicle(
                jamie, "1HGCM82633A004352", "JAM-101", "Oregon", "Toyota", "Corolla", 2020));
        Vehicle subaru = vehicleRepository.save(vehicle(
                sam, "2T1BURHE5JC123456", "SRV-202", "Oregon", "Subaru", "Outback", 2018));
        Vehicle honda = vehicleRepository.save(vehicle(
                morgan, "1HGCV1F30NA123456", "MP-303", "Oregon", "Honda", "Civic", 2022));
        Vehicle ford = vehicleRepository.save(vehicle(
                taylor, "1FADP3F27HL123456", "TN-404", "Oregon", "Ford", "Focus", 2017));

        RepairJob inProgress = new RepairJob(
                jamie, toyota, "Brake vibration and squealing at low speed");
        inProgress.updateNotes(
                inProgress.getReportedSymptoms(),
                "Front brake pads are worn; rotors need resurfacing.");
        inProgress.transitionTo(RepairJobStatus.DIAGNOSING);
        inProgress.transitionTo(RepairJobStatus.APPROVED);
        inProgress.transitionTo(RepairJobStatus.IN_PROGRESS);
        repairJobRepository.save(inProgress);

        RepairJob awaitingApproval = new RepairJob(
                sam, subaru, "Engine warning light and reduced fuel economy");
        awaitingApproval.updateNotes(
                awaitingApproval.getReportedSymptoms(),
                "Oxygen sensor fault confirmed; replacement recommended.");
        awaitingApproval.transitionTo(RepairJobStatus.DIAGNOSING);
        repairJobRepository.save(awaitingApproval);
        var estimate = estimateService.create(awaitingApproval.getId(), new EstimateCreateRequest(List.of(
                new EstimateItemRequest(
                        EstimateItemType.LABOR,
                        "Oxygen sensor replacement",
                        BigDecimal.valueOf(1.5),
                        BigDecimal.valueOf(125)),
                new EstimateItemRequest(
                        EstimateItemType.PART,
                        "Upstream oxygen sensor",
                        BigDecimal.ONE,
                        BigDecimal.valueOf(89.95)))));
        estimateService.send(awaitingApproval.getId(), estimate.id());

        RepairJob readyForPickup = new RepairJob(
                morgan, honda, "Scheduled maintenance and tire rotation");
        readyForPickup.updateNotes(
                readyForPickup.getReportedSymptoms(),
                "Oil and filter replaced; tires rotated; inspection complete.");
        readyForPickup.transitionTo(RepairJobStatus.DIAGNOSING);
        readyForPickup.transitionTo(RepairJobStatus.APPROVED);
        readyForPickup.transitionTo(RepairJobStatus.IN_PROGRESS);
        readyForPickup.transitionTo(RepairJobStatus.READY_FOR_PICKUP);
        repairJobRepository.save(readyForPickup);

        appointmentService.create(new AppointmentCreateRequest(
                taylor.getId(),
                ford.getId(),
                Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.MINUTES),
                "Inspect a clunk from the front suspension"));
    }

    private static Vehicle vehicle(
            Customer customer,
            String vin,
            String licensePlate,
            String plateRegion,
            String make,
            String model,
            int year) {
        return new Vehicle(customer, vin, licensePlate, plateRegion, make, model, year);
    }
}
