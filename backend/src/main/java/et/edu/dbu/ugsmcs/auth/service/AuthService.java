package et.edu.dbu.ugsmcs.auth.service;

import et.edu.dbu.ugsmcs.auth.dto.LoginRequest;
import et.edu.dbu.ugsmcs.auth.dto.LoginResponse;
import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import et.edu.dbu.ugsmcs.auth.entity.AppUser;
import et.edu.dbu.ugsmcs.auth.repository.UserRepository;
import et.edu.dbu.ugsmcs.shared.exception.AccountDisabledException;
import et.edu.dbu.ugsmcs.shared.exception.AccountLockedException;
import et.edu.dbu.ugsmcs.shared.exception.InvalidCredentialsException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** Authentication service (FR-3.1). */
public class AuthService {

    private final UserRepository repository;
    private final PasswordService passwordService;
    private final AuthenticationManager authenticationManager;

    public AuthService(UserRepository repository,
                       PasswordService passwordService,
                       AuthenticationManager authenticationManager) {
        this.repository = repository;
        this.passwordService = passwordService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        AppUser user = repository.findByUsername(request.username())
                .orElseThrow(InvalidCredentialsException::new);

        Instant now = Instant.now();
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new AccountLockedException(user.getLockedUntil());
        }
        if (user.getAccountStatus() == AccountStatus.DISABLED) {
            throw new AccountDisabledException();
        }

        if (!passwordService.matches(request.password(), user.getPasswordHash())) {
            int failures = user.getFailedAttempts() + 1;
            if (failures >= 5) {
                user.setFailedAttempts(0);
                user.setLockedUntil(now.plus(5, ChronoUnit.MINUTES));
            } else {
                user.setFailedAttempts(failures);
            }
            repository.save(user);
            throw new InvalidCredentialsException();
        }

        if (user.getFailedAttempts() > 0 || user.getLockedUntil() != null) {
            user.setFailedAttempts(0);
            user.setLockedUntil(null);
            repository.save(user);
        }

        // Establish the Spring Security session (issues JSESSIONID cookie)
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            SecurityContextHolder.getContext().setAuthentication(auth);
        } catch (BadCredentialsException e) {
            throw new InvalidCredentialsException();
        } catch (LockedException e) {
            throw new AccountLockedException(now.plus(5, ChronoUnit.MINUTES));
        } catch (DisabledException e) {
            throw new AccountDisabledException();
        }

        return LoginResponse.from(user);
    }
}

