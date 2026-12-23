package et.edu.dbu.ugsmcs.auth.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.auth.dto.CreateUserRequest;
import et.edu.dbu.ugsmcs.auth.dto.UserResponse;
import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import et.edu.dbu.ugsmcs.auth.entity.AppUser;
import et.edu.dbu.ugsmcs.auth.entity.Role;
import et.edu.dbu.ugsmcs.auth.repository.UserRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAdminServiceTest {

    private static final String ACTOR = "admin";

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuditService auditService;

    UserAdminService service;

    @BeforeEach
    void setUp() {
        service = new UserAdminService(userRepository, passwordEncoder, auditService);
        lenient().when(passwordEncoder.encode(anyString())).thenReturn("$2a$10$HASHED");
        lenient().when(userRepository.save(any(AppUser.class)))
                .thenAnswer(inv -> {
                    AppUser u = inv.getArgument(0);
                    if (u.getId() == null) {
                        setField(u, "id", 100L);
                    }
                    return u;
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

    private AppUser officer(Long id, AccountStatus status) {
        AppUser u = new AppUser("officer1", "$2a$10$HASHED", "Officer One",
                Role.SECURITY_OFFICER, false);
        u.setAccountStatus(status);
        setField(u, "id", id);
        return u;
    }

    private AppUser admin(Long id) {
        AppUser u = new AppUser("admin", "$2a$10$HASHED", "Admin User",
                Role.ADMINISTRATOR, false);
        setField(u, "id", id);
        return u;
    }

    // ---- 1. createOfficer creates a Security Officer account -----------

    @Test
    void createOfficer_creates_account_with_role_SECURITY_OFFICER() {
        when(userRepository.existsByUsername("new_officer")).thenReturn(false);

        UserResponse result = service.createOfficer(
                new CreateUserRequest("new_officer", "New Officer", "Password123"),
                ACTOR);

        assertThat(result.username()).isEqualTo("new_officer");
        assertThat(result.fullName()).isEqualTo("New Officer");
        assertThat(result.role()).isEqualTo(Role.SECURITY_OFFICER);
        assertThat(result.accountStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(userRepository).save(any(AppUser.class));
        verify(auditService).record(eq(ACTOR), eq("USER_CREATED"), eq("User"),
                eq(100L), eq(null), eq("new_officer"), any());
    }

    // ---- 2. createOfficer rejects duplicate username -------------------

    @Test
    void createOfficer_duplicate_username_throws() {
        when(userRepository.existsByUsername("officer1")).thenReturn(true);

        assertThatThrownBy(() -> service.createOfficer(
                new CreateUserRequest("officer1", "Another One", "Password123"),
                ACTOR))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("officer1");

        verify(userRepository, never()).save(any());
        verify(auditService, never()).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 3. createOfficer sets mustChangePassword true -----------------

    @Test
    void createOfficer_sets_mustChangePassword_true() {
        when(userRepository.existsByUsername("fresh")).thenReturn(false);

        UserResponse result = service.createOfficer(
                new CreateUserRequest("fresh", "Fresh Officer", "Password123"),
                ACTOR);

        assertThat(result.mustChangePassword()).isTrue();
    }

    // ---- 4. createOfficer trims the username and fullName --------------

    @Test
    void createOfficer_trims_username_and_fullName() {
        when(userRepository.existsByUsername("trimmed")).thenReturn(false);

        UserResponse result = service.createOfficer(
                new CreateUserRequest("  trimmed  ", "  Trimmed Name  ", "Password123"),
                ACTOR);

        assertThat(result.username()).isEqualTo("trimmed");
        assertThat(result.fullName()).isEqualTo("Trimmed Name");
    }

    // ---- 5. findAll returns all users ----------------------------------

    @Test
    void findAll_returns_all_users() {
        when(userRepository.findAll()).thenReturn(List.of(
                officer(1L, AccountStatus.ACTIVE),
                officer(2L, AccountStatus.DISABLED),
                admin(3L)));

        List<UserResponse> result = service.findAll();

        assertThat(result).hasSize(3);
        assertThat(result).extracting(UserResponse::username)
                .containsExactly("officer1", "officer1", "admin");
    }

    // ---- 6. setStatus disables an officer and audits ------------------

    @Test
    void setStatus_disables_officer_and_audits() {
        AppUser o = officer(1L, AccountStatus.ACTIVE);
        when(userRepository.findById(1L)).thenReturn(Optional.of(o));

        UserResponse result = service.setStatus(1L, AccountStatus.DISABLED, ACTOR);

        assertThat(result.accountStatus()).isEqualTo(AccountStatus.DISABLED);
        assertThat(o.getAccountStatus()).isEqualTo(AccountStatus.DISABLED);
        verify(auditService).record(eq(ACTOR), eq("USER_STATUS_CHANGED"), eq("User"),
                eq(1L), eq("ACTIVE"), eq("DISABLED"), any());
    }

    // ---- 7. setStatus re-enables an officer ---------------------------

    @Test
    void setStatus_re_enables_officer() {
        AppUser o = officer(1L, AccountStatus.DISABLED);
        when(userRepository.findById(1L)).thenReturn(Optional.of(o));

        UserResponse result = service.setStatus(1L, AccountStatus.ACTIVE, ACTOR);

        assertThat(result.accountStatus()).isEqualTo(AccountStatus.ACTIVE);
        verify(auditService).record(eq(ACTOR), eq("USER_STATUS_CHANGED"), eq("User"),
                eq(1L), eq("DISABLED"), eq("ACTIVE"), any());
    }

    // ---- 8. setStatus rejects Administrator account -------------------

    @Test
    void setStatus_throws_when_target_is_an_administrator() {
        AppUser a = admin(1L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(a));

        assertThatThrownBy(() -> service.setStatus(1L, AccountStatus.DISABLED, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Security Officer");

        verify(userRepository, never()).save(any());
    }

    // ---- 9. setStatus throws when user does not exist -----------------

    @Test
    void setStatus_throws_when_user_not_found() {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.setStatus(999L, AccountStatus.DISABLED, ACTOR))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }

    // ---- 10. resetPassword hashes the new password, forces change, clears lock

    @Test
    void resetPassword_updates_password_forces_change_and_clears_lock() {
        AppUser o = officer(1L, AccountStatus.ACTIVE);
        o.setFailedAttempts(4);
        o.setLockedUntil(java.time.Instant.parse("2099-01-01T00:00:00Z"));
        when(userRepository.findById(1L)).thenReturn(Optional.of(o));
        when(passwordEncoder.encode("NewPass123")).thenReturn("$2a$10$NEWHASH");

        service.resetPassword(1L, "NewPass123", ACTOR);

        assertThat(o.getPasswordHash()).isEqualTo("$2a$10$NEWHASH");
        assertThat(o.isMustChangePassword()).isTrue();
        assertThat(o.getFailedAttempts()).isZero();
        assertThat(o.getLockedUntil()).isNull();
        verify(auditService).record(eq(ACTOR), eq("PASSWORD_RESET"), eq("User"),
                eq(1L), eq(null), eq(null), any());
    }

    // ---- 11. resetPassword rejects Administrator account --------------

    @Test
    void resetPassword_throws_when_target_is_an_administrator() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin(1L)));

        assertThatThrownBy(() -> service.resetPassword(1L, "NewPass123", ACTOR))
                .isInstanceOf(BusinessRuleException.class);

        verify(userRepository, never()).save(any());
    }
}
