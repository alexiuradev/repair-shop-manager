package com.repairshop.customer;

import com.repairshop.appointment.repository.AppointmentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class CustomerVehicleApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private VehicleRepository vehicleRepository;

    @Autowired
    private EstimateRepository estimateRepository;

    @Autowired
    private RepairJobRepository repairJobRepository;

    @Autowired
    private CustomerRepository customerRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @BeforeEach
    void cleanDatabase() {
        appointmentRepository.deleteAll();
        estimateRepository.deleteAll();
        repairJobRepository.deleteAll();
        vehicleRepository.deleteAll();
        customerRepository.deleteAll();
    }

    @Test
    void createsSearchesAndUpdatesCustomer() throws Exception {
        String response = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": " Alex Morgan ",
                                  "email": "ALEX@example.com",
                                  "phone": " 555-0100 "
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Alex Morgan"))
                .andExpect(jsonPath("$.email").value("alex@example.com"))
                .andExpect(jsonPath("$.phone").value("555-0100"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long customerId = objectMapper.readTree(response).get("id").asLong();

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(customerId));

        mockMvc.perform(get("/api/customers").param("search", "alex@EXAMPLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(customerId));

        mockMvc.perform(put("/api/customers/{id}", customerId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Alex Morgan Jr","email":"alex@example.com","phone":null}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alex Morgan Jr"));
    }

    @Test
    void validatesCustomerFieldsAndRejectsDuplicateEmail() throws Exception {
        String customer = """
                {"fullName":"Alex Morgan","email":"alex@example.com","phone":null}
                """;
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(customer))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":" ","email":"not-an-email","phone":null}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists())
                .andExpect(jsonPath("$.errors.email").exists());

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Another Customer","email":"ALEX@example.com","phone":null}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void validatesVehicleCustomerAndVin() throws Exception {
        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": null,
                                  "vin": "not-a-vin",
                                  "licensePlate": "ABC123",
                                  "plateRegion": "California",
                                  "make": "Honda",
                                  "model": "Accord",
                                  "modelYear": 2003
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.customerId").exists())
                .andExpect(jsonPath("$.errors.vin").exists());
    }

    @Test
    void createsSearchesAndDeletesVehicleBeforeItsCustomer() throws Exception {
        String customerResponse = mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Jamie Lee","email":null,"phone":"555-0101"}
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long customerId = objectMapper.readTree(customerResponse).get("id").asLong();
        String vehicleRequest = vehicleRequest(customerId, "1HGCM82633A004352", "ABC123");

        String vehicleResponse = mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vin").value("1HGCM82633A004352"))
                .andExpect(jsonPath("$.licensePlate").value("ABC123"))
                .andExpect(jsonPath("$.customerName").value("Jamie Lee"))
                .andExpect(jsonPath("$.customerId").value(customerId))
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode vehicle = objectMapper.readTree(vehicleResponse);
        long vehicleId = vehicle.get("id").asLong();

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(vehicleId));

        mockMvc.perform(get("/api/vehicles").param("search", "abc123").param("customerId", "" + customerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vin").value("1HGCM82633A004352"));

        mockMvc.perform(post("/api/vehicles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleRequest(customerId, "1HGCM82633A004353", "abc123")))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/customers/{id}", customerId))
                .andExpect(status().isConflict());

        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleRequest(customerId, "1HGCM82633A004352", "XYZ789")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate").value("XYZ789"));

        mockMvc.perform(delete("/api/vehicles/{id}", vehicleId))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/customers/{id}", customerId))
                .andExpect(status().isNoContent());
    }

    private String vehicleRequest(long customerId, String vin, String licensePlate) {
        return """
                {
                  "customerId": %d,
                  "vin": "%s",
                  "licensePlate": "%s",
                  "plateRegion": "California",
                  "make": "Honda",
                  "model": "Accord",
                  "modelYear": 2003
                }
                """.formatted(customerId, vin, licensePlate);
    }
}
