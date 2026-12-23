package et.edu.dbu.ugsmcs.auth.controller;

import et.edu.dbu.ugsmcs.auth.dto.CreateUserRequest;
import et.edu.dbu.ugsmcs.auth.dto.ResetPasswordRequest;
import et.edu.dbu.ugsmcs.auth.dto.StatusRequest;
import et.edu.dbu.ugsmcs.auth.dto.UserResponse;
import et.edu.dbu.ugsmcs.auth.service.UserAdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-3.12.1-3.12.4  Admin user-management interface
 * FR-3.12.15         restricted to Administrator accounts
 * FR-3.1.18          Admin creates Security Officer accounts
 * FR-3.1.19          Admin disables / re-enables accounts
 * FR-3.1.12          Admin resets Security Officer passwords
 */
@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMINISTRATOR')")
/** Administrator user management endpoints. */
public class UserAdminController {

    private final UserAdminService service;

    public UserAdminController(UserAdminService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@Valid @RequestBody CreateUserRequest request, Authentication auth) {
        return service.createOfficer(request, auth.getName());
    }

    @GetMapping
    public List<UserResponse> list() {
        return service.findAll();
    }

    @PutMapping("/{id}/status")
    public UserResponse setStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest request,
                                  Authentication auth) {
        return service.setStatus(id, request.status(), auth.getName());
    }

    @PutMapping("/{id}/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@PathVariable Long id, @Valid @RequestBody ResetPasswordRequest request,
                              Authentication auth) {
        service.resetPassword(id, request.newPassword(), auth.getName());
    }
}

