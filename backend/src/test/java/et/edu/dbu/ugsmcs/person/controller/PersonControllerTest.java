package et.edu.dbu.ugsmcs.person.controller;

import tools.jackson.databind.ObjectMapper;
import et.edu.dbu.ugsmcs.person.dto.PersonRequest;
import et.edu.dbu.ugsmcs.person.dto.PersonResponse;
import et.edu.dbu.ugsmcs.person.dto.PersonUpdateRequest;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.service.PersonService;
import et.edu.dbu.ugsmcs.shared.service.FileStorageService;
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
 * PersonController tests (UC-02, UC-03).
 *
 * Security tests (8 and 9) prove that /api/admin/persons/{id}/deactivate is
 * Administrator-only (FR-3.12.15) via both the /api/admin/** URL rule in
 * SecurityConfig and ? note ? no @PreAuthorize on the method. The URL rule
 * alone protects it. If the URL rule is ever removed, these tests fail.
 */
@WebMvcTest(PersonController.class)
@Import(SecurityConfig.class)
class PersonControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @MockitoBean private PersonService service;
    @MockitoBean private FileStorageService fileStorage;

    private PersonResponse studentResponse() {
        return new PersonResponse(
                100L,
                PersonType.STUDENT,
                "Test Student",
                "STU-001",
                null,
                null,
                null,
                "+251900000000",
                true,
                false);
    }

    private PersonRequest studentRequest() {
        return new PersonRequest(
                PersonType.STUDENT,
                "Test Student",
                "STU-001",
                null,
                null,
                "+251900000000",
                true);
    }

    // ---- 1. Officer registers a student -> 201 ------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void register_student_returns_201() throws Exception {
        when(service.register(any(PersonRequest.class), eq("officer1")))
                .thenReturn(studentResponse());

        mvc.perform(post("/api/persons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(studentRequest())))
           .andExpect(status().isCreated())
           .andExpect(jsonPath("$.id").value(100))
           .andExpect(jsonPath("$.fullName").value("Test Student"))
           .andExpect(jsonPath("$.personType").value("STUDENT"))
           .andExpect(jsonPath("$.identificationNumber").value("STU-001"));

        verify(service).register(any(PersonRequest.class), eq("officer1"));
    }

    // ---- 2. Register with blank fullName -> 400 -----------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void register_with_blank_fullName_returns_400() throws Exception {
        PersonRequest invalid = new PersonRequest(
                PersonType.STUDENT,
                "",
                "STU-001",
                null,
                null,
                null,
                true);

        mvc.perform(post("/api/persons")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(invalid)))
           .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ---- 3. Officer searches persons -> 200 ---------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void search_returns_200_with_list() throws Exception {
        when(service.search(null)).thenReturn(List.of(studentResponse()));

        mvc.perform(get("/api/persons"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].fullName").value("Test Student"))
           .andExpect(jsonPath("$[0].personType").value("STUDENT"));
    }

    // ---- 4. Search with query parameter ------------------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void search_passes_query_to_service() throws Exception {
        when(service.search("STU-001")).thenReturn(List.of(studentResponse()));

        mvc.perform(get("/api/persons").param("q", "STU-001"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$[0].identificationNumber").value("STU-001"));

        verify(service).search("STU-001");
    }

    // ---- 5. Officer gets a person by id -> 200 -----------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void get_by_id_returns_200_when_found() throws Exception {
        when(service.findById(100L)).thenReturn(studentResponse());

        mvc.perform(get("/api/persons/100"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.id").value(100))
           .andExpect(jsonPath("$.identificationNumber").value("STU-001"));
    }

    // ---- 6. Officer gets a missing person -> 404 ---------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void get_by_id_returns_404_when_not_found() throws Exception {
        when(service.findById(999L))
                .thenThrow(new ResourceNotFoundException("Person not found: 999"));

        mvc.perform(get("/api/persons/999"))
           .andExpect(status().isNotFound())
           .andExpect(jsonPath("$.status").value(404));
    }

    // ---- 7. Officer updates permitted fields -> 200 ------------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void update_returns_200_with_new_values() throws Exception {
        PersonResponse updated = new PersonResponse(
                100L, PersonType.STUDENT, "Updated Name", "STU-001",
                null, null, null, "+251911111111", false, false);
        when(service.update(eq(100L), any(PersonUpdateRequest.class), eq("officer1")))
                .thenReturn(updated);

        mvc.perform(put("/api/persons/100")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        new PersonUpdateRequest("Updated Name", "+251911111111"))))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.fullName").value("Updated Name"))
           .andExpect(jsonPath("$.phone").value("+251911111111"));
    }

    // ---- 8. Security Officer cannot deactivate -> 403 -----------------

    @Test
    @WithMockUser(username = "officer1", roles = "SECURITY_OFFICER")
    void security_officer_cannot_deactivate_person() throws Exception {
        mvc.perform(post("/api/admin/persons/100/deactivate"))
           .andExpect(status().isForbidden());
    }

    // ---- 9. Admin can deactivate a person -> 200 ---------------------

    @Test
    @WithMockUser(username = "admin", roles = "ADMINISTRATOR")
    void admin_can_deactivate_person() throws Exception {
        PersonResponse deactivated = new PersonResponse(
                100L, PersonType.STUDENT, "Test Student", "STU-001",
                null, null, null, "+251900000000", false, false);
        when(service.deactivate(100L, "admin")).thenReturn(deactivated);

        mvc.perform(post("/api/admin/persons/100/deactivate"))
           .andExpect(status().isOk())
           .andExpect(jsonPath("$.active").value(false));

        verify(service).deactivate(100L, "admin");
    }
}










