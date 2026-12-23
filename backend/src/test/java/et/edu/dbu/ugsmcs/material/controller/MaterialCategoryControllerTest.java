package et.edu.dbu.ugsmcs.material.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.material.dto.CategoryRequest;
import et.edu.dbu.ugsmcs.material.dto.CategoryResponse;
import et.edu.dbu.ugsmcs.material.service.MaterialCategoryService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MaterialCategoryController tests.
 *
 * FR-3.12.15: only Administrators may create or update categories.
 * Tests 4 and 5 prove the @PreAuthorize("hasRole('ADMINISTRATOR')")
 * annotations on create() and update() actually block Security Officers.
 *
 * Reading categories (list, get) remains open to any authenticated user
 * ? a Security Officer needs to see the list to register materials.
 */
@WebMvcTest(MaterialCategoryController.class)
@Import(SecurityConfig.class)
class MaterialCategoryControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private MaterialCategoryService service;

    private CategoryResponse projector() {
        return new CategoryResponse(100L, "Projectors", "Projector category", true);
    }

    // ---- 1. Officer can list categories -> 200 ------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void list_returns_200_with_categories() throws Exception {
        when(service.findAll()).thenReturn(List.of(projector()));

        mvc.perform(get("/api/categories"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].id").value(100))
           .andExpect(jsonPath("$[0].name").value("Projectors"))
           .andExpect(jsonPath("$[0].active").value(true));
    }

    // ---- 2. Officer can get a category by id -> 200 ------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void get_by_id_returns_200_when_found() throws Exception {
        when(service.findById(100L)).thenReturn(projector());

        mvc.perform(get("/api/categories/100"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.name").value("Projectors"));
    }

    // ---- 3. Admin can create a category -> 201 ----------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_create_category() throws Exception {
        when(service.create(any(CategoryRequest.class), eq("admin")))
                .thenReturn(projector());

        mvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CategoryRequest("Projectors", "Projector category", true))))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.name").value("Projectors"))
           .andExpect(jsonPath("$.active").value(true));

        verify(service).create(any(CategoryRequest.class), eq("admin"));
    }

    // ---- 4. Security Officer cannot create -> 403 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_create_category() throws Exception {
        mvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CategoryRequest("Fake", "Fake category", true))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 5. Security Officer cannot update -> 403 --------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_update_category() throws Exception {
        mvc.perform(put("/api/categories/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CategoryRequest("Renamed", "desc", true))))
           .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    // ---- 6. Admin create with blank name -> 400 ---------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_create_with_blank_name_returns_400() throws Exception {
        mvc.perform(post("/api/categories")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new CategoryRequest("", "desc", true))))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
