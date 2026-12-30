package com.repairshop.appointment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repairshop.appointment.repository.AppointmentRepository;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.repairjob.repository.EstimateRepository;
import com.repairshop.repairjob.repository.RepairJobRepository;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class AppointmentApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private EstimateRepository estimateRepository;

    @Autowired
    private RepairJobRepository repairJobRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @BeforeEach
    void cleanDatabase() {
        appointmentRepository.deleteAll();
        estimateRepository.deleteAll();
        repairJobRepository.deleteAll();
        vehicleRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void schedulesAppointmentAndCheckingInOpensOnlyOneRepairJob() throws Exception {
        long customerId = createCustomer("Jamie Lee");
        long vehicleId = createVehicle(customerId);
        Instant scheduledAt = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        String appointment = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "vehicleId": %d,
                                  "scheduledAt": "%s",
                                  "concern": "Brake noise"
                                }
                                """.formatted(customerId, vehicleId, scheduledAt)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("BOOKED"))
                .andExpect(jsonPath("$.customerName").value("Jamie Lee"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long appointmentId = objectMapper.readTree(appointment).get("id").asLong();

        Instant from = scheduledAt.minus(1, ChronoUnit.HOURS);
        Instant to = scheduledAt.plus(1, ChronoUnit.HOURS);
        mockMvc.perform(get("/api/appointments")
                        .param("from", from.toString())
                        .param("to", to.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(appointmentId));

        String checkedIn = mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"))
                .andExpect(jsonPath("$.repairJobId").isNumber())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long repairJobId = objectMapper.readTree(checkedIn).get("repairJobId").asLong();

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repairJobId").value(repairJobId));
        org.assertj.core.api.Assertions.assertThat(repairJobRepository.count()).isEqualTo(1);
    }

    @Test
    void rejectsAppointmentsForAnotherCustomersVehicleAndInvalidTransitions() throws Exception {
        long customerId = createCustomer("Jamie Lee");
        long otherCustomerId = createCustomer("Taylor Morgan");
        long vehicleId = createVehicle(customerId);
        Instant scheduledAt = Instant.now().plus(1, ChronoUnit.DAYS);
        String request = """
                {
                  "customerId": %d,
                  "vehicleId": %d,
                  "scheduledAt": "%s",
                  "concern": "Brake noise"
                }
                """.formatted(otherCustomerId, vehicleId, scheduledAt);
        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict());

        String validRequest = """
                {
                  "customerId": %d,
                  "vehicleId": %d,
                  "scheduledAt": "%s",
                  "concern": "Brake noise"
                }
                """.formatted(customerId, vehicleId, scheduledAt);
        String response = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long appointmentId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CHECKED_IN\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isConflict());
    }

    private long createCustomer(String name) throws Exception {
        String response = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"%s","email":null,"phone":null}
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }

    private long createVehicle(long customerId) throws Exception {
        String response = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "vin": null,
                                  "licensePlate": "ABC123",
                                  "plateRegion": "California",
                                  "make": "Honda",
                                  "model": "Accord",
                                  "modelYear": 2003
                                }
                                """.formatted(customerId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(response).get("id").asLong();
    }
}
