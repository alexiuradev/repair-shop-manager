package com.repairshop.repairjob;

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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class RepairJobApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EstimateRepository estimateRepository;

    @Autowired
    private RepairJobRepository repairJobRepository;

    @Autowired
    private VehicleRepository vehicleRepository;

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
    void runsRepairJobThroughVersionedEstimateApprovalAndCompletion() throws Exception {
        long customerId = createCustomer("Jamie Lee");
        long vehicleId = createVehicle(customerId);
        String jobResponse = mockMvc.perform(post("/api/repair-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "vehicleId": %d,
                                  "reportedSymptoms": "Engine warning light is on"
                                }
                                """.formatted(customerId, vehicleId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("INTAKE"))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long jobId = objectMapper.readTree(jobResponse).get("id").asLong();

        mockMvc.perform(get("/api/repair-jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(jobId));

        mockMvc.perform(get("/api/repair-jobs").param("search", "Accord"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(jobId));

        mockMvc.perform(patch("/api/repair-jobs/{id}/status", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_PROGRESS\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(patch("/api/repair-jobs/{id}/status", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DIAGNOSING\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DIAGNOSING"));

        mockMvc.perform(put("/api/repair-jobs/{id}/notes", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "reportedSymptoms": "Engine warning light is on",
                                  "diagnostics": "Fault code P0420; inspect catalytic converter"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.diagnostics").value("Fault code P0420; inspect catalytic converter"));

        String firstEstimateResponse = mockMvc.perform(post("/api/repair-jobs/{id}/estimates", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {
                                      "type": "LABOR",
                                      "description": "Diagnostic and repair labor",
                                      "quantity": 2,
                                      "unitPrice": 120.00
                                    },
                                    {
                                      "type": "PART",
                                      "description": "Oxygen sensor",
                                      "quantity": 1,
                                      "unitPrice": 49.99
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.total").value(289.99))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long firstEstimateId = objectMapper.readTree(firstEstimateResponse).get("id").asLong();

        mockMvc.perform(post("/api/repair-jobs/{jobId}/estimates/{estimateId}/send", jobId, firstEstimateId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SENT"));
        mockMvc.perform(post("/api/repair-jobs/{jobId}/estimates/{estimateId}/decision", jobId, firstEstimateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"DECLINE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DECLINED"));

        String revisedEstimateResponse = mockMvc.perform(post("/api/repair-jobs/{id}/estimates", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "items": [
                                    {
                                      "type": "LABOR",
                                      "description": "Approved repair labor",
                                      "quantity": 1.5,
                                      "unitPrice": 120.00
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(2))
                .andExpect(jsonPath("$.total").value(180.00))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long revisedEstimateId = objectMapper.readTree(revisedEstimateResponse).get("id").asLong();

        mockMvc.perform(post("/api/repair-jobs/{jobId}/estimates/{estimateId}/send", jobId, revisedEstimateId))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/repair-jobs/{jobId}/estimates/{estimateId}/decision", jobId, revisedEstimateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        mockMvc.perform(get("/api/repair-jobs/{id}", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));
        mockMvc.perform(get("/api/repair-jobs/{jobId}/estimates", jobId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].status").value("DECLINED"))
                .andExpect(jsonPath("$[1].status").value("APPROVED"));

        changeStatus(jobId, "IN_PROGRESS", "IN_PROGRESS");
        changeStatus(jobId, "READY_FOR_PICKUP", "READY_FOR_PICKUP");
        changeStatus(jobId, "COMPLETED", "COMPLETED");
        changeStatus(jobId, "IN_PROGRESS", null);

        mockMvc.perform(get("/api/repair-jobs").param("status", "COMPLETED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(jobId));
    }

    @Test
    void rejectsMismatchedCustomerAndVehicleAndInvalidEstimate() throws Exception {
        long customerId = createCustomer("Jamie Lee");
        long otherCustomerId = createCustomer("Taylor Morgan");
        long vehicleId = createVehicle(customerId);

        mockMvc.perform(post("/api/repair-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "vehicleId": %d,
                                  "reportedSymptoms": "Brake noise"
                                }
                                """.formatted(otherCustomerId, vehicleId)))
                .andExpect(status().isConflict());

        String jobResponse = mockMvc.perform(post("/api/repair-jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId": %d,
                                  "vehicleId": %d,
                                  "reportedSymptoms": "Brake noise"
                                }
                                """.formatted(customerId, vehicleId)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        JsonNode job = objectMapper.readTree(jobResponse);
        long jobId = job.get("id").asLong();

        mockMvc.perform(post("/api/repair-jobs/{id}/estimates", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(patch("/api/repair-jobs/{id}/status", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void publishesRepairWorkflowInOpenApiDocument() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Repair Shop Manager API"))
                .andExpect(jsonPath("$.paths['/api/repair-jobs'].post").exists())
                .andExpect(jsonPath("$.paths['/api/repair-jobs/{jobId}/estimates/{estimateId}/decision'].post")
                        .exists());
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

    private void changeStatus(long jobId, String nextStatus, String expectedStatus) throws Exception {
        var result = mockMvc.perform(patch("/api/repair-jobs/{id}/status", jobId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"%s"}
                                """.formatted(nextStatus)));
        if (expectedStatus == null) {
            result.andExpect(status().isConflict());
        } else {
            result.andExpect(status().isOk()).andExpect(jsonPath("$.status").value(expectedStatus));
        }
    }
}
