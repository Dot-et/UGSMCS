package et.edu.dbu.ugsmcs.auth.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.auth.dto.CreateUserRequest;
import et.edu.dbu.ugsmcs.auth.dto.ResetPasswordRequest;
import et.edu.dbu.ugsmcs.auth.dto.StatusRequest;
import et.edu.dbu.ugsmcs.auth.dto.UserResponse;
import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import et.edu.dbu.ugsmcs.auth.entity.Role;
import et.edu.dbu.ugsmcs.auth.service.UserAdminService;
import et.edu.dbu.ugsmcs.shared.config.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * FR-3.12.15: role-based access control on user administration.
 *
 * The @Import(SecurityConfig.class) is REQUIRED ? without it, @WebMvcTest does
 * not load the SecurityConfig's @EnableMethodSecurity, and @PreAuthorize
 * becomes a silent no-op. The "officer cannot access" tests would pass
 * with 200 OK, proving nothing.
 */
@WebMvcTest(UserAdminController.class)
@Import(SecurityConfig.class)
class UserAdminControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean  private UserAdminService service;

    private UserResponse officerResponse() {
        return new UserResponse(100L, "new_officer", "New Officer",
                Role.SECURITY_OFFICER, AccountStatus.ACTIVE, true);
    }

    // ---- 1. admin can list users (GET) --------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_list_users() throws Exception {
        when(service.findAll()).thenReturn(List.of(officerResponse()));

        mvc.perform(get("/api/admin/users"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].username").value("new_officer"))
           .andExpect(jsonPath("$[0].role").value("SECURITY_OFFICER"));
    }

    // ---- 2. admin can create an officer (POST) ------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_create_officer() throws Exception {
        when(service.createOfficer(any(CreateUserRequest.class), eq("admin")))
                .thenReturn(officerResponse());

        mvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CreateUserRequest("new_officer", "New Officer", "Password123"))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.username").value("new_officer"))
           .andExpect(jsonPath("$.role").value("SECURITY_OFFICER"));

        verify(service).createOfficer(any(CreateUserRequest.class), eq("admin"));
    }

    // ---- 3. admin can disable an officer (PUT status) -----------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_disable_officer() throws Exception {
        UserResponse disabled = new UserResponse(100L, "new_officer", "New Officer",
                Role.SECURITY_OFFICER, AccountStatus.DISABLED, true);
        when(service.setStatus(eq(100L), eq(AccountStatus.DISABLED), eq("admin")))
                .thenReturn(disabled);

        mvc.perform(put("/api/admin/users/100/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new StatusRequest(AccountStatus.DISABLED))))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.accountStatus").value("DISABLED"));

        verify(service).setStatus(eq(100L), eq(AccountStatus.DISABLED), eq("admin"));
    }

    // ---- 4. admin can reset password (PUT password) -------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_reset_password() throws Exception {
        mvc.perform(put("/api/admin/users/100/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ResetPasswordRequest("NewPass123"))))
           .andExpect(status().isNoContent());

        verify(service).resetPassword(eq(100L), eq("NewPass123"), eq("admin"));
    }

    // ---- 5. Security Officer gets 403 on GET --------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_list_users() throws Exception {
        mvc.perform(get("/api/admin/users"))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 6. Security Officer gets 403 on POST -------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_create_officer() throws Exception {
        mvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CreateUserRequest("another", "Another", "Password123"))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 7. Security Officer gets 403 on PUT status -------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_change_status() throws Exception {
        mvc.perform(put("/api/admin/users/100/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new StatusRequest(AccountStatus.DISABLED))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 8. Security Officer gets 403 on PUT password -----------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_reset_password() throws Exception {
        mvc.perform(put("/api/admin/users/100/password")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new ResetPasswordRequest("NewPass123"))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 9. unauthenticated requests are rejected ---------------------

    @Test
    void unauthenticated_cannot_list_users() throws Exception {
        mvc.perform(get("/api/admin/users"))
           .andExpect(status().is4xxClientError());

        verifyNoInteractions(service);
    }

    // ---- 10. validation: create with blank username -> 400 ------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_create_with_blank_username_returns_400() throws Exception {
        mvc.perform(post("/api/admin/users")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CreateUserRequest("", "New Officer", "Password123"))))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}


