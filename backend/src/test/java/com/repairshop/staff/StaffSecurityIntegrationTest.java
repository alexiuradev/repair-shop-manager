package com.repairshop.staff;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.repairshop.staff.repository.StaffUserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.ActiveProfiles;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaffSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StaffUserRepository staffUserRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void requiresAuthenticationForShopDataAndAllowsHealthCheck() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Authentication is required."));
    }

    @Test
    void loginCreatesSessionAndLogoutInvalidatesIt() throws Exception {
        MvcResult csrfResponse = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String csrfToken = objectMapper.readTree(csrfResponse.getResponse().getContentAsString())
                .get("token")
                .asText();
        MockHttpSession csrfSession = (MockHttpSession) csrfResponse.getRequest().getSession(false);

        var login = mockMvc.perform(post("/api/auth/login")
                        .session(csrfSession)
                        .header("X-CSRF-TOKEN", csrfToken)
                        .param("username", "TEST-OWNER")
                        .param("password", "test-owner-password-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("test-owner"))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("OWNER"));

        MvcResult refreshedCsrf = mockMvc.perform(get("/api/auth/csrf").session(session))
                .andExpect(status().isOk())
                .andReturn();
        String logoutCsrfToken = objectMapper.readTree(refreshedCsrf.getResponse().getContentAsString())
                .get("token")
                .asText();
        mockMvc.perform(post("/api/auth/logout")
                        .session(session)
                        .header("X-CSRF-TOKEN", logoutCsrfToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void ownersCanCreateStaffAndTechniciansCannotManageStaff() throws Exception {
        String request = """
                {"username":"New-Advisor","password":"a-long-test-password","role":"SERVICE_ADVISOR"}
                """;
        mockMvc.perform(post("/api/staff")
                        .with(user("test-owner").roles("OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("new-advisor"))
                .andExpect(jsonPath("$.role").value("SERVICE_ADVISOR"));

        var savedUser = staffUserRepository.findByUsername("new-advisor").orElseThrow();
        org.assertj.core.api.Assertions.assertThat(savedUser.getPasswordHash())
                .isNotEqualTo("a-long-test-password");

        mockMvc.perform(get("/api/staff")
                        .with(user("mechanic").roles("TECHNICIAN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void refusesToDisableTheLastActiveOwner() throws Exception {
        long ownerId = staffUserRepository.findByUsername("test-owner").orElseThrow().getId();
        mockMvc.perform(patch("/api/staff/{id}/enabled", ownerId)
                        .with(user("test-owner").roles("OWNER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("The last active owner account cannot be disabled."));
    }

    @Test
    void csrfIsRequiredForMutationsAndTechniciansCannotCreateEstimates() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .with(user("advisor").roles("SERVICE_ADVISOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Jamie Lee","email":null,"phone":null}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/repair-jobs/1/estimates")
                        .with(user("mechanic").roles("TECHNICIAN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void techniciansCanViewButCannotScheduleAppointments() throws Exception {
        mockMvc.perform(get("/api/appointments")
                        .param("from", "2026-12-30T00:00:00Z")
                        .param("to", "2026-12-31T00:00:00Z")
                        .with(user("mechanic").roles("TECHNICIAN")))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/appointments")
                        .with(user("mechanic").roles("TECHNICIAN"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }
}
