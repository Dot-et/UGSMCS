package et.edu.dbu.ugsmcs.auth.controller;

import et.edu.dbu.ugsmcs.auth.dto.LoginRequest;
import et.edu.dbu.ugsmcs.auth.dto.LoginResponse;
import et.edu.dbu.ugsmcs.auth.service.AuthService;
import et.edu.dbu.ugsmcs.shared.exception.AccountDisabledException;
import et.edu.dbu.ugsmcs.shared.exception.AccountLockedException;
import et.edu.dbu.ugsmcs.shared.exception.InvalidCredentialsException;
import tools.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private AuthService service;

    private String body(String username, String password) throws Exception {
        return json.writeValueAsString(new LoginRequest(username, password));
    }

    @Test
    void login_returns_200_and_user_info() throws Exception {
        when(service.login(any())).thenReturn(
                new LoginResponse(1L, "admin", "System Administrator",
                        "ADMINISTRATOR", true));

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("admin", "ChangeMe123")))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.username").value("admin"))
           .andExpect(jsonPath("$.role").value("ADMINISTRATOR"))
           .andExpect(jsonPath("$.mustChangePassword").value(true));
    }

    @Test
    void login_returns_400_when_password_is_too_short() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("admin", "short")))
           .andExpect(status().isBadRequest())
           .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void login_returns_400_when_username_is_blank() throws Exception {
        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("   ", "ChangeMe123")))
           .andExpect(status().isBadRequest());
    }

    @Test
    void login_returns_401_when_credentials_are_wrong() throws Exception {
        when(service.login(any())).thenThrow(new InvalidCredentialsException());

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("admin", "wrongpass")))
           .andExpect(status().isUnauthorized())
           .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    void login_returns_403_when_account_is_disabled() throws Exception {
        when(service.login(any())).thenThrow(new AccountDisabledException());

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("admin", "ChangeMe123")))
           .andExpect(status().isForbidden())
           .andExpect(jsonPath("$.message").value("Account is disabled"));
    }

    @Test
    void login_returns_423_when_account_is_locked() throws Exception {
        when(service.login(any()))
                .thenThrow(new AccountLockedException(
                        Instant.now().plus(3, ChronoUnit.MINUTES)));

        mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body("admin", "ChangeMe123")))
           .andExpect(status().isLocked());
    }
}
