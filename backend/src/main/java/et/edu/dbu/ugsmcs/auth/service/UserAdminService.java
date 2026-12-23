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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Administrator functions for Security Officer accounts (UC-10, FR-3.1.12, 3.1.18, 3.1.19). */
@Service
/** Administrator user management service (FR-3.1.18). */
public class UserAdminService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserAdminService(UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            AuditService auditService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public UserResponse createOfficer(CreateUserRequest request, String actor) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        AppUser user = new AppUser(username, passwordEncoder.encode(request.password()),
                request.fullName().trim(), Role.SECURITY_OFFICER);
        user.setMustChangePassword(true);
        AppUser saved = userRepository.save(user);
        auditService.record(actor, "USER_CREATED", "User", saved.getId(), null, username,
                "Security Officer account created");
        return UserResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Transactional
    public UserResponse setStatus(Long id, AccountStatus status, String actor) {
        AppUser user = getOfficer(id);
        AccountStatus old = user.getAccountStatus();
        user.setAccountStatus(status);
        AppUser saved = userRepository.save(user);
        auditService.record(actor, "USER_STATUS_CHANGED", "User", id, old.name(), status.name(),
                "Account status of " + user.getUsername());
        return UserResponse.from(saved);
    }

    @Transactional
    public void resetPassword(Long id, String newPassword, String actor) {
        AppUser user = getOfficer(id);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(true);
        user.clearLock();
        userRepository.save(user);
        auditService.record(actor, "PASSWORD_RESET", "User", id, null, null,
                "Password reset for " + user.getUsername());
    }

    private AppUser getOfficer(Long id) {
        AppUser user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
        if (user.getRole() != Role.SECURITY_OFFICER) {
            throw new BusinessRuleException("Only Security Officer accounts can be managed here");
        }
        return user;
    }
}
