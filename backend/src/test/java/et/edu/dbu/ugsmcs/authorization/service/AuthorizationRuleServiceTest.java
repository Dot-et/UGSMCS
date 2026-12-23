package et.edu.dbu.ugsmcs.authorization.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.authorization.dto.AuthorizationRuleResponse;
import et.edu.dbu.ugsmcs.authorization.entity.AuthorizationRule;
import et.edu.dbu.ugsmcs.authorization.repository.AuthorizationRuleRepository;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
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
class AuthorizationRuleServiceTest {

    private static final String ACTOR = "admin";

    @Mock AuthorizationRuleRepository repository;
    @Mock AuditService auditService;

    AuthorizationRuleService service;

    @BeforeEach
    void setUp() {
        service = new AuthorizationRuleService(repository, auditService);
        lenient().when(repository.save(any(AuthorizationRule.class)))
                .thenAnswer(inv -> {
                    AuthorizationRule r = inv.getArgument(0);
                    if (r.getId() == null) {
                        setField(r, "id", 100L);
                    }
                    return r;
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

    private MaterialCategory category(Long id, String name) {
        MaterialCategory c = new MaterialCategory(name, "desc");
        setField(c, "id", id);
        return c;
    }

    private AuthorizationRule rule(MaterialCategory category, boolean required, Long id) {
        AuthorizationRule r = new AuthorizationRule(category, required, null);
        setField(r, "id", id);
        return r;
    }

    // ---- 1. createDefault saves a rule with required=false -----------

    @Test
    void createDefault_saves_rule_with_required_false() {
        MaterialCategory c = category(1L, "Projectors");

        AuthorizationRule result = service.createDefault(c);

        assertThat(result.getCategory()).isSameAs(c);
        assertThat(result.isAuthorizationRequired()).isFalse();
        verify(repository).save(any(AuthorizationRule.class));
    }

    // ---- 2. isRequired returns true when rule requires auth -----------

    @Test
    void isRequired_returns_true_when_rule_requires_authorization() {
        when(repository.findByCategoryId(1L))
                .thenReturn(Optional.of(rule(category(1L, "Projectors"), true, 100L)));

        assertThat(service.isRequired(1L)).isTrue();
    }

    // ---- 3. isRequired returns false when rule does not require -------

    @Test
    void isRequired_returns_false_when_rule_does_not_require_authorization() {
        when(repository.findByCategoryId(1L))
                .thenReturn(Optional.of(rule(category(1L, "Laptops"), false, 100L)));

        assertThat(service.isRequired(1L)).isFalse();
    }

    // ---- 4. isRequired returns false when no rule exists --------------

    @Test
    void isRequired_returns_false_when_no_rule_exists() {
        when(repository.findByCategoryId(999L)).thenReturn(Optional.empty());

        assertThat(service.isRequired(999L)).isFalse();
    }

    // ---- 5. setRequired updates the rule and audits -------------------

    @Test
    void setRequired_updates_rule_and_audits() {
        MaterialCategory c = category(1L, "Projectors");
        AuthorizationRule existing = rule(c, false, 100L);
        when(repository.findByCategoryId(1L)).thenReturn(Optional.of(existing));

        AuthorizationRuleResponse result = service.setRequired(1L, true, ACTOR);

        assertThat(result.authorizationRequired()).isTrue();
        verify(repository).save(existing);
        verify(auditService).record(eq(ACTOR), eq("AUTHORIZATION_RULE_CHANGED"),
                eq("AuthorizationRule"), eq(100L),
                eq("false"), eq("true"), any());
    }

    // ---- 6. setRequired throws when category has no rule --------------

    @Test
    void setRequired_throws_when_rule_not_found() {
        when(repository.findByCategoryId(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setRequired(999L, true, ACTOR))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");

        verify(repository, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 7. findByCategory returns the DTO when rule exists -----------

    @Test
    void findByCategory_returns_rule_when_exists() {
        when(repository.findByCategoryId(1L))
                .thenReturn(Optional.of(rule(category(1L, "Projectors"), true, 100L)));

        AuthorizationRuleResponse result = service.findByCategory(1L);

        assertThat(result.authorizationRequired()).isTrue();
        assertThat(result.categoryId()).isEqualTo(1L);
    }

    // ---- 8. findByCategory throws when no rule ------------------------

    @Test
    void findByCategory_throws_when_rule_not_found() {
        when(repository.findByCategoryId(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByCategory(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }
}

