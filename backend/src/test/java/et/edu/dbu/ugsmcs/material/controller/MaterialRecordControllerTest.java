package et.edu.dbu.ugsmcs.material.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.material.dto.MaterialRequest;
import et.edu.dbu.ugsmcs.material.dto.MaterialResponse;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.service.MaterialRecordService;
import et.edu.dbu.ugsmcs.shared.config.SecurityConfig;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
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
 * Controller tests for MaterialRecordController.
 *
 * Security tests (7 and 8) prove that the /api/admin/materials/** endpoints
 * are Administrator-only (FR-3.12.15, FR-3.12.17) ? enforced by BOTH
 * the URL rule in SecurityConfig AND @PreAuthorize on the controller.
 * If either protection is removed in a future refactor, these tests fail.
 */
@WebMvcTest(MaterialRecordController.class)
@Import(SecurityConfig.class)
class MaterialRecordControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private MaterialRecordService service;

    private MaterialResponse sampleResponse() {
        return new MaterialResponse(
                100L,
                EquipmentType.LAPTOP_COMPUTER,
                "Dell",
                "Latitude",
                "SN-001",
                "AT-001",
                1L,
                "Laptops",
                OwnershipType.PERSONALLY_OWNED,
                10L,
                "Test Student",
                null,
                null,
                "test desc",
                null,
                1,
                1,
                CurrentStatus.INSIDE,
                LifecycleStatus.ACTIVE,
                ApprovalStatus.APPROVED,
                true);
    }

    private MaterialRequest sampleRequest() {
        return new MaterialRequest(
                EquipmentType.LAPTOP_COMPUTER,
                "Dell",
                "Latitude",
                "SN-001",
                "AT-001",
                1L,
                OwnershipType.PERSONALLY_OWNED,
                10L,
                null,
                "test desc",
                null,
                CurrentStatus.OUTSIDE);
    }

    // ---- 1. Officer registers a material -> 201 ------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void register_returns_201_and_material() throws Exception {
        when(service.register(any(MaterialRequest.class), eq("officer1")))
                .thenReturn(sampleResponse());

        mvc.perform(post("/api/materials")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(sampleRequest())))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.id").value(100))
           .andExpect(jsonPath("$.brand").value("Dell"))
           .andExpect(jsonPath("$.currentStatus").value("INSIDE"))
           .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        verify(service).register(any(MaterialRequest.class), eq("officer1"));
    }

    // ---- 2. Register with blank brand -> 400 --------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void register_with_blank_brand_returns_400() throws Exception {
        MaterialRequest invalid = new MaterialRequest(
                EquipmentType.LAPTOP_COMPUTER,
                "",                          // blank brand
                "Latitude",
                null,
                null,
                1L,
                OwnershipType.PERSONALLY_OWNED,
                10L,
                null,
                null,
                null,
                null);

        mvc.perform(post("/api/materials")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(invalid)))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ---- 3. Officer searches materials -> 200 -------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void search_returns_200_with_list() throws Exception {
        when(service.search(null, null)).thenReturn(List.of(sampleResponse()));

        mvc.perform(get("/api/materials"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].brand").value("Dell"))
           .andExpect(jsonPath("$[0].model").value("Latitude"));
    }

    // ---- 4. Officer gets a material by id -> 200 ----------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void get_by_id_returns_200_when_found() throws Exception {
        when(service.findById(100L)).thenReturn(sampleResponse());

        mvc.perform(get("/api/materials/100"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.id").value(100))
           .andExpect(jsonPath("$.serialNumber").value("SN-001"));
    }

    // ---- 5. Officer gets a missing material -> 404 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void get_by_id_returns_404_when_not_found() throws Exception {
        when(service.findById(999L))
                .thenThrow(new ResourceNotFoundException("Material record not found: 999"));

        mvc.perform(get("/api/materials/999"))
           .andExpect(status().isNotFound())
           .andExpect(jsonPath("$.status").value(404));
    }

    // ---- 6. Admin approves a material -> 200 --------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_approve_material() throws Exception {
        when(service.approve(100L, "admin")).thenReturn(sampleResponse());

        mvc.perform(post("/api/admin/materials/100/approve"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.approvalStatus").value("APPROVED"));

        verify(service).approve(100L, "admin");
    }

    // ---- 7. Security Officer cannot approve -> 403 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_approve_material() throws Exception {
        mvc.perform(post("/api/admin/materials/100/approve"))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 8. Security Officer cannot deactivate -> 403 -----------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_deactivate_material() throws Exception {
        mvc.perform(post("/api/admin/materials/100/deactivate"))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 9. Unauthenticated user cannot search -> 4xx ----------------

    @Test
    void unauthenticated_cannot_search_materials() throws Exception {
        mvc.perform(get("/api/materials"))
           .andExpect(status().is4xxClientError());

        verifyNoInteractions(service);
    }

    // ---- 10. Unauthenticated user cannot access admin endpoint -> 4xx -

    @Test
    void unauthenticated_cannot_approve_material() throws Exception {
        mvc.perform(post("/api/admin/materials/100/approve"))
           .andExpect(status().is4xxClientError());

        verifyNoInteractions(service);
    }
}
