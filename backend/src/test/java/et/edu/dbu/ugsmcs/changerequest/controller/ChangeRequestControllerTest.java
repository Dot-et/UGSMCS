package et.edu.dbu.ugsmcs.changerequest.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestInput;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestResponse;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestStatus;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestType;
import et.edu.dbu.ugsmcs.changerequest.service.ChangeRequestService;
import et.edu.dbu.ugsmcs.shared.config.SecurityConfig;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * ChangeRequestController tests (FR-3.12.8-3.12.11).
 *
 * Security tests 4 and 5 prove the /api/admin/change-requests/** endpoints
 * are Administrator-only ? via the SecurityConfig URL rule. The controller
 * has no @PreAuthorize on admin endpoints because the URL rule covers it.
 */
@WebMvcTest(ChangeRequestController.class)
@Import(SecurityConfig.class)
class ChangeRequestControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private ChangeRequestService service;

    private ChangeRequestResponse pendingResponse() {
        return new ChangeRequestResponse(
                100L,
                RequestType.RESTRICTED_FIELD_CHANGE,
                "PERSON",
                1L,
                "identificationNumber",
                "NEW-001",
                "Correction of typo",
                "officer1",
                Instant.parse("2026-12-20T19:00:00Z"),
                RequestStatus.PENDING,
                null, null, null);
    }

    private ChangeRequestInput input() {
        return new ChangeRequestInput(
                RequestType.RESTRICTED_FIELD_CHANGE,
                "PERSON",
                1L,
                "identificationNumber",
                "NEW-001",
                "Correction of typo");
    }

    // ---- 1. Officer submits a request -> 201 -------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void officer_can_submit_change_request() throws Exception {
        when(service.submit(any(ChangeRequestInput.class), eq("officer1")))
                .thenReturn(pendingResponse());

        mvc.perform(post("/api/change-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(input())))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.id").value(100))
           .andExpect(jsonPath("$.status").value("PENDING"))
           .andExpect(jsonPath("$.proposedValue").value("NEW-001"));

        verify(service).submit(any(ChangeRequestInput.class), eq("officer1"));
    }

    // ---- 2. Submit with blank reason -> 400 --------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void submit_with_blank_reason_returns_400() throws Exception {
        ChangeRequestInput invalid = new ChangeRequestInput(
                RequestType.RESTRICTED_FIELD_CHANGE,
                "PERSON", 1L, "identificationNumber", "X", "");

        mvc.perform(post("/api/change-requests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(invalid)))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ---- 3. Officer sees only own requests -> 200 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void officer_can_see_own_requests() throws Exception {
        when(service.listMine("officer1")).thenReturn(List.of(pendingResponse()));

        mvc.perform(get("/api/change-requests/mine"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].requestedBy").value("officer1"))
           .andExpect(jsonPath("$[0].status").value("PENDING"));
    }

    // ---- 4. Officer cannot see admin pending list -> 403 -------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_list_pending_requests() throws Exception {
        mvc.perform(get("/api/admin/change-requests"))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 5. Officer cannot approve -> 403 ----------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_approve() throws Exception {
        mvc.perform(post("/api/admin/change-requests/100/approve"))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 6. Admin approves -> 200 -------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_approve() throws Exception {
        ChangeRequestResponse approved = new ChangeRequestResponse(
                100L, RequestType.RESTRICTED_FIELD_CHANGE, "PERSON", 1L,
                "identificationNumber", "NEW-001", "Correction of typo",
                "officer1", Instant.parse("2026-12-20T19:00:00Z"),
                RequestStatus.APPROVED,
                "admin", Instant.parse("2026-12-20T19:30:00Z"), "OK");
        when(service.approve(eq(100L), eq("admin"), any())).thenReturn(approved);

        mvc.perform(post("/api/admin/change-requests/100/approve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("\"Approved ? good reason\""))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.status").value("APPROVED"))
           .andExpect(jsonPath("$.decidedBy").value("admin"));

        verify(service).approve(eq(100L), eq("admin"), any());
    }

    // ---- 7. Admin rejects -> 200 -------------------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_reject() throws Exception {
        ChangeRequestResponse rejected = new ChangeRequestResponse(
                100L, RequestType.RESTRICTED_FIELD_CHANGE, "PERSON", 1L,
                "identificationNumber", "NEW-001", "Correction of typo",
                "officer1", Instant.parse("2026-12-20T19:00:00Z"),
                RequestStatus.REJECTED,
                "admin", Instant.parse("2026-12-20T19:30:00Z"), "Not justified");
        when(service.reject(eq(100L), eq("admin"), any())).thenReturn(rejected);

        mvc.perform(post("/api/admin/change-requests/100/reject")
                .contentType(MediaType.APPLICATION_JSON)
                .content("\"Not justified\""))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.status").value("REJECTED"))
           .andExpect(jsonPath("$.decisionNote").value("Not justified"));
    }
}
