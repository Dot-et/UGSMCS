package et.edu.dbu.ugsmcs.auth.dto;

import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import et.edu.dbu.ugsmcs.auth.entity.AppUser;
import et.edu.dbu.ugsmcs.auth.entity.Role;

public record UserResponse(Long id, String username, String fullName, Role role,
                           AccountStatus accountStatus, boolean mustChangePassword) {

    public static UserResponse from(AppUser u) {
        return new UserResponse(u.getId(), u.getUsername(), u.getFullName(), u.getRole(),
                u.getAccountStatus(), u.isMustChangePassword());
    }
}