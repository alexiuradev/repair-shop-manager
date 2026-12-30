package com.repairshop.customerportal;

import com.repairshop.appointment.repository.AppointmentRepository;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.customerportal.repository.CustomerPortalTokenRepository;
import com.repairshop.customerportal.service.CustomerPortalTokenService;
import com.repairshop.notification.repository.NotificationOutboxRepository;
import com.repairshop.repairjob.api.EstimateCreateRequest;
import com.repairshop.repairjob.api.EstimateItemRequest;
import com.repairshop.repairjob.domain.EstimateItemType;
import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import com.repairshop.repairjob.repository.EstimateRepository;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.repairjob.service.EstimateService;
import com.repairshop.vehicle.domain.Vehicle;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerPortalApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private NotificationOutboxRepository notificationOutboxRepository;

    @Autowired
    private CustomerPortalTokenRepository tokenRepository;

    @Autowired
    private EstimateRepository estimateRepository;

    @Autowired
    private RepairJobRepository repairJobRepository;

    @Autowired
    private EstimateService estimateService;

    @Autowired
    private CustomerPortalTokenService tokenService;

    @BeforeEach
    void cleanDatabase() {
        appointmentRepository.deleteAll();
        notificationOutboxRepository.deleteAll();
        tokenRepository.deleteAll();
        estimateRepository.deleteAll();
        repairJobRepository.deleteAll();
        vehicleRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void publicPortalShowsJobAndAllowsCustomerToApproveLatestEstimate() throws Exception {
        RepairJob job = createRepairJob();
        job.transitionTo(RepairJobStatus.DIAGNOSING);
        repairJobRepository.save(job);

        var estimate = estimateService.create(job.getId(), new EstimateCreateRequest(List.of(
                new EstimateItemRequest(
                        EstimateItemType.LABOR,
                        "Brake inspection",
                        BigDecimal.ONE,
                        new BigDecimal("120.00")))));
        estimateService.send(job.getId(), estimate.id());
        String token = tokenService.issue(job.getId());

        mockMvc.perform(get("/api/customer-portal/{token}", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(job.getId()))
                .andExpect(jsonPath("$.status").value("AWAITING_APPROVAL"))
                .andExpect(jsonPath("$.latestEstimate.status").value("SENT"))
                .andExpect(jsonPath("$.latestEstimate.total").value(120.00))
                .andExpect(jsonPath("$.customerName").doesNotExist());

        mockMvc.perform(post("/api/customer-portal/{token}/decision", token)
                        .with(SecurityMockMvcRequestPostProcessors.csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.latestEstimate.status").value("APPROVED"));
    }

    @Test
    void rejectsInvalidPortalTokens() throws Exception {
        mockMvc.perform(get("/api/customer-portal/{token}", "A".repeat(43)))
                .andExpect(status().isNotFound());
    }

    private RepairJob createRepairJob() {
        Customer customer = customerRepository.save(new Customer("Jamie Lee", "jamie@example.com", null));
        Vehicle vehicle = vehicleRepository.save(new Vehicle(
                customer, null, "ABC123", "California", "Honda", "Accord", 2003));
        return repairJobRepository.save(new RepairJob(customer, vehicle, "Brake noise"));
    }
}
