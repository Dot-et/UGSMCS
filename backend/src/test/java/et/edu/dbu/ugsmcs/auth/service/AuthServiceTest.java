package et.edu.dbu.ugsmcs.auth.service;

import et.edu.dbu.ugsmcs.auth.dto.LoginRequest;
import et.edu.dbu.ugsmcs.auth.dto.LoginResponse;
import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import et.edu.dbu.ugsmcs.auth.entity.AppUser;
import et.edu.dbu.ugsmcs.auth.entity.Role;
import et.edu.dbu.ugsmcs.auth.repository.UserRepository;
import et.edu.dbu.ugsmcs.shared.exception.AccountDisabledException;
import et.edu.dbu.ugsmcs.shared.exception.AccountLockedException;
import et.edu.dbu.ugsmcs.shared.exception.InvalidCredentialsException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.lenient;
import static org.mockito.ArgumentMatchers.any;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository repository;
    @Mock AuthenticationManager authenticationManager;
    @Mock PasswordService passwordService;

    @InjectMocks AuthService service;
    @BeforeEach void setUp() { lenient().when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
        .thenReturn(org.mockito.Mockito.mock(Authentication.class)); }

    private AppUser activeUser() {
        return new AppUser("officer1", "HASHED", "Officer One",
                Role.SECURITY_OFFICER, false);
    }

    @Test
    void login_succeeds_with_valid_credentials() {
        AppUser user = activeUser();
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));
        when(passwordService.matches("secret123", "HASHED")).thenReturn(true);

        LoginResponse response = service.login(new LoginRequest("officer1", "secret123"));

        assertThat(response.username()).isEqualTo("officer1");
        assertThat(response.role()).isEqualTo("SECURITY_OFFICER");
        assertThat(response.mustChangePassword()).isFalse();
    }

    @Test
    void login_fails_with_unknown_username() {
        when(repository.findByUsername("nobody")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(new LoginRequest("nobody", "anything")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid username or password");
    }

    @Test
    void login_fails_with_wrong_password_increments_counter() {
        AppUser user = activeUser();
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));
        when(passwordService.matches("wrong", "HASHED")).thenReturn(false);

        assertThatThrownBy(() -> service.login(new LoginRequest("officer1", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
        assertThat(user.getFailedAttempts()).isEqualTo(1);
        verify(repository).save(user);
    }

    @Test
    void five_failed_attempts_lock_account_for_five_minutes() {
        AppUser user = activeUser();
        user.setFailedAttempts(4);
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));
        when(passwordService.matches(anyString(), anyString())).thenReturn(false);

        Instant before = Instant.now();
        assertThatThrownBy(() -> service.login(new LoginRequest("officer1", "wrong")))
                .isInstanceOf(InvalidCredentialsException.class);
        Instant after = Instant.now();

        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil())
                .isAfterOrEqualTo(before.plus(5, ChronoUnit.MINUTES).minusSeconds(1))
                .isBeforeOrEqualTo(after.plus(5, ChronoUnit.MINUTES).plusSeconds(1));
        verify(repository).save(user);
    }

    @Test
    void login_is_rejected_when_account_is_currently_locked() {
        AppUser user = activeUser();
        user.setLockedUntil(Instant.now().plus(2, ChronoUnit.MINUTES));
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("officer1", "secret123")))
                .isInstanceOf(AccountLockedException.class);
        verify(passwordService, never()).matches(anyString(), anyString());
    }

    @Test
    void login_succeeds_after_lock_expires() {
        AppUser user = activeUser();
        user.setLockedUntil(Instant.now().minus(1, ChronoUnit.MINUTES));
        user.setFailedAttempts(4);
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));
        when(passwordService.matches("secret123", "HASHED")).thenReturn(true);

        LoginResponse response = service.login(new LoginRequest("officer1", "secret123"));

        assertThat(response.username()).isEqualTo("officer1");
        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
        verify(repository).save(user);
    }

    @Test
    void login_is_rejected_when_account_is_disabled() {
        AppUser user = activeUser();
        user.setAccountStatus(AccountStatus.DISABLED);
        when(repository.findByUsername("officer1")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login(new LoginRequest("officer1", "secret123")))
                .isInstanceOf(AccountDisabledException.class);
        verify(passwordService, never()).matches(anyString(), anyString());
    }
}


