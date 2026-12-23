package et.edu.dbu.ugsmcs.person.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.person.dto.EntityRequest;
import et.edu.dbu.ugsmcs.person.dto.EntityResponse;
import et.edu.dbu.ugsmcs.person.service.ResponsibleEntityService;
import et.edu.dbu.ugsmcs.shared.config.SecurityConfig;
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
 * ResponsibleEntityController tests.
 *
 * Security test 3 proves that POST /api/admin/entities is Administrator-only
 * (FR-3.12.15) via the /api/admin/** URL rule in SecurityConfig. The endpoint
 * has no @PreAuthorize ? it depends entirely on the URL rule. If that rule is
 * ever removed, this test fails.
 */
@WebMvcTest(ResponsibleEntityController.class)
@Import(SecurityConfig.class)
class ResponsibleEntityControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private ResponsibleEntityService service;

    private EntityResponse department() {
        return new EntityResponse(100L, "Computer Science Department",
                "The CS department", true);
    }

    // ---- 1. Officer can list entities -> 200 --------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void list_returns_200_with_entities() throws Exception {
        when(service.findAll()).thenReturn(List.of(department()));

        mvc.perform(get("/api/entities"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].id").value(100))
           .andExpect(jsonPath("$[0].name").value("Computer Science Department"))
           .andExpect(jsonPath("$[0].active").value(true));
    }

    // ---- 2. Admin can create an entity -> 201 ------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_create_entity() throws Exception {
        when(service.create(any(EntityRequest.class), eq("admin")))
                .thenReturn(department());

        mvc.perform(post("/api/admin/entities")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new EntityRequest("Computer Science Department",
                                          "The CS department"))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.name").value("Computer Science Department"))
           .andExpect(jsonPath("$.active").value(true));

        verify(service).create(any(EntityRequest.class), eq("admin"));
    }

    // ---- 3. Security Officer cannot create -> 403 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_create_entity() throws Exception {
        mvc.perform(post("/api/admin/entities")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new EntityRequest("Some Department", "desc"))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 4. Create with blank name -> 400 ----------------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_create_with_blank_name_returns_400() throws Exception {
        mvc.perform(post("/api/admin/entities")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new EntityRequest("", "desc"))))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
