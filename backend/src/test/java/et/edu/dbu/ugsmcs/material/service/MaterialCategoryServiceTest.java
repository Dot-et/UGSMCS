package et.edu.dbu.ugsmcs.material.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.authorization.service.AuthorizationRuleService;
import et.edu.dbu.ugsmcs.material.dto.CategoryRequest;
import et.edu.dbu.ugsmcs.material.dto.CategoryResponse;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.repository.MaterialCategoryRepository;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaterialCategoryServiceTest {

    private static final String ACTOR = "officer1";

    @Mock MaterialCategoryRepository repository;
    @Mock AuthorizationRuleService ruleService;
    @Mock AuditService auditService;

    MaterialCategoryService service;

    @BeforeEach
    void setUp() {
        service = new MaterialCategoryService(repository, ruleService, auditService);
        lenient().when(repository.save(any(MaterialCategory.class)))
                .thenAnswer(inv -> {
                    MaterialCategory c = inv.getArgument(0);
                    if (c.getId() == null) {
                        setField(c, "id", 100L);
                    }
                    return c;
                });
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot set " + name, e);
        }
    }

    private MaterialCategory existing(String name, String description, boolean active) {
        MaterialCategory c = new MaterialCategory(name, description);
        c.setActive(active);
        setField(c, "id", 100L);
        return c;
    }

    // ---- 1. create saves new category ---------------------------------

    @Test
    void create_saves_new_category() {
        when(repository.existsByName("Projectors")).thenReturn(false);

        CategoryResponse result = service.create(
                new CategoryRequest("Projectors", "Projector category", null),
                ACTOR);

        assertThat(result.name()).isEqualTo("Projectors");
        assertThat(result.description()).isEqualTo("Projector category");
        assertThat(result.active()).isTrue();
        verify(repository).save(any(MaterialCategory.class));
        verify(ruleService).createDefault(any(MaterialCategory.class));
        verify(auditService).record(eq(ACTOR), eq("CATEGORY_CREATED"),
                eq("MaterialCategory"), any(), any(), any(), any());
    }

    // ---- 2. create trims the name -------------------------------------

    @Test
    void create_trims_name_before_saving() {
        when(repository.existsByName("Laptop")).thenReturn(false);

        CategoryResponse result = service.create(
                new CategoryRequest("  Laptop  ", null, null),
                ACTOR);

        assertThat(result.name()).isEqualTo("Laptop");
    }

    // ---- 3. create sets active=true when not provided -----------------

    @Test
    void create_defaults_active_to_true_when_null() {
        when(repository.existsByName("Desktop")).thenReturn(false);

        CategoryResponse result = service.create(
                new CategoryRequest("Desktop", null, null),
                ACTOR);

        assertThat(result.active()).isTrue();
    }

    // ---- 4. create with active=false ----------------------------------

    @Test
    void create_respects_active_false_when_provided() {
        when(repository.existsByName("Disabled")).thenReturn(false);

        CategoryResponse result = service.create(
                new CategoryRequest("Disabled", null, false),
                ACTOR);

        assertThat(result.active()).isFalse();
    }

    // ---- 5. duplicate name throws -------------------------------------

    @Test
    void create_duplicate_name_throws() {
        when(repository.existsByName("Desktop")).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                new CategoryRequest("Desktop", null, null), ACTOR))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Desktop");

        verify(repository, never()).save(any());
        verify(ruleService, never()).createDefault(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 6. findAll returns all ---------------------------------------

    @Test
    void findAll_returns_all_categories() {
        when(repository.findAll()).thenReturn(List.of(
                existing("Desktop", "d", true),
                existing("Laptop", "l", true)));

        List<CategoryResponse> result = service.findAll();

        assertThat(result).hasSize(2);
        assertThat(result).extracting(CategoryResponse::name)
                .containsExactly("Desktop", "Laptop");
    }

    // ---- 7. findById returns when found -------------------------------

    @Test
    void findById_returns_when_found() {
        when(repository.findById(100L))
                .thenReturn(Optional.of(existing("Projector", "p", true)));

        CategoryResponse result = service.findById(100L);

        assertThat(result.name()).isEqualTo("Projector");
        assertThat(result.active()).isTrue();
    }

    // ---- 8. findById throws when not found ----------------------------

    @Test
    void findById_throws_when_not_found() {
        when(repository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    // ---- 9. update changes fields when name is unique -----------------

    @Test
    void update_changes_fields_when_name_is_unique() {
        MaterialCategory existing = existing("Desktop", "old desc", true);
        when(repository.findById(100L)).thenReturn(Optional.of(existing));
        when(repository.existsByName("Desktop-New")).thenReturn(false);

        CategoryResponse result = service.update(100L,
                new CategoryRequest("Desktop-New", "new desc", false),
                ACTOR);

        assertThat(result.name()).isEqualTo("Desktop-New");
        assertThat(result.description()).isEqualTo("new desc");
        assertThat(result.active()).isFalse();
        verify(auditService).record(eq(ACTOR), eq("CATEGORY_UPDATED"),
                eq("MaterialCategory"), eq(100L), eq("Desktop"),
                eq("Desktop-New"), any());
    }

    // ---- 10. update rejects name that belongs to another category -----

    @Test
    void update_throws_when_new_name_belongs_to_other_category() {
        MaterialCategory existing = existing("Desktop", "old", true);
        when(repository.findById(100L)).thenReturn(Optional.of(existing));
        when(repository.existsByName("Laptop")).thenReturn(true);

        assertThatThrownBy(() -> service.update(100L,
                new CategoryRequest("Laptop", null, null), ACTOR))
                .isInstanceOf(DuplicateResourceException.class);

        verify(repository, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 11. update allows keeping the same name ----------------------

    @Test
    void update_allows_same_name_for_same_category() {
        MaterialCategory existing = existing("Desktop", "old", true);
        when(repository.findById(100L)).thenReturn(Optional.of(existing));

        CategoryResponse result = service.update(100L,
                new CategoryRequest("Desktop", "new desc", true), ACTOR);

        assertThat(result.description()).isEqualTo("new desc");
        verify(repository, never()).existsByName(any());
    }
}
