package et.edu.dbu.ugsmcs.downtime.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordInput;
import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordResponse;
import et.edu.dbu.ugsmcs.downtime.entity.DowntimeApprovalStatus;
import et.edu.dbu.ugsmcs.downtime.entity.ReconciliationStatus;
import et.edu.dbu.ugsmcs.downtime.service.DowntimeReconciliationService;
import et.edu.dbu.ugsmcs.shared.config.SecurityConfig;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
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

@WebMvcTest(DowntimeController.class)
@Import(SecurityConfig.class)
class DowntimeControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private DowntimeReconciliationService service;

    private DowntimeRecordResponse pendingResponse() {
        return new DowntimeRecordResponse(100L, "DWN-001", 1L,
                TransactionType.ENTRY, "officer1",
                Instant.parse("2026-12-19T10:00:00Z"), null,
                DowntimeApprovalStatus.PENDING, null, null,
                ReconciliationStatus.PENDING, null, null, null);
    }

    private DowntimeRecordInput input() {
        return new DowntimeRecordInput("DWN-001", 1L, TransactionType.ENTRY,
                Instant.parse("2026-12-19T10:00:00Z"), null);
    }

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void officer_can_submit_downtime_record() throws Exception {
        when(service.submit(any(DowntimeRecordInput.class), eq("officer1")))
                .thenReturn(pendingResponse());

        mvc.perform(post("/api/downtime-records")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(input())))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.downtimeReferenceNo").value("DWN-001"))
           .andExpect(jsonPath("$.approvalStatus").value("PENDING"));
    }

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void officer_can_see_own_records() throws Exception {
        when(service.listByOfficer("officer1")).thenReturn(List.of(pendingResponse()));

        mvc.perform(get("/api/downtime-records/mine"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].downtimeReferenceNo").value("DWN-001"));
    }

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_see_pending_approval() throws Exception {
        mvc.perform(get("/api/admin/downtime-records/pending-approval"))
           .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_approve() throws Exception {
        mvc.perform(post("/api/admin/downtime-records/100/approve"))
           .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_list_pending_approval() throws Exception {
        when(service.listPendingApproval()).thenReturn(List.of(pendingResponse()));

        mvc.perform(get("/api/admin/downtime-records/pending-approval"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].approvalStatus").value("PENDING"));
    }

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_approve() throws Exception {
        DowntimeRecordResponse approved = new DowntimeRecordResponse(100L, "DWN-001", 1L,
                TransactionType.ENTRY, "officer1",
                Instant.parse("2026-12-19T10:00:00Z"), null,
                DowntimeApprovalStatus.APPROVED, "admin",
                Instant.parse("2026-12-20T21:00:00Z"),
                ReconciliationStatus.PENDING, null, null, null);
        when(service.approve(eq(100L), eq("admin"), any())).thenReturn(approved);

        mvc.perform(post("/api/admin/downtime-records/100/approve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("\"Verified\""))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));
    }

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void officer_can_reconcile() throws Exception {
        DowntimeRecordResponse reconciled = new DowntimeRecordResponse(100L, "DWN-001", 1L,
                TransactionType.ENTRY, "officer1",
                Instant.parse("2026-12-19T10:00:00Z"), null,
                DowntimeApprovalStatus.APPROVED, "admin",
                Instant.parse("2026-12-20T21:00:00Z"),
                ReconciliationStatus.RECONCILED, "officer1",
                Instant.parse("2026-12-20T21:30:00Z"), "Done");
        when(service.reconcile(eq(100L), eq("officer1"), any())).thenReturn(reconciled);

        mvc.perform(post("/api/downtime-records/100/reconcile")
                .contentType(MediaType.APPLICATION_JSON)
                .content("\"Done\""))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.reconciliationStatus").value("RECONCILED"));
    }
}
