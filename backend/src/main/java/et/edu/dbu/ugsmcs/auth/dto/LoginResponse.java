package et.edu.dbu.ugsmcs.auth.dto;

import et.edu.dbu.ugsmcs.auth.entity.AppUser;

/**
 * Safe response DTO ? never includes passwordHash (NFR-5.2.6).
 */
public record LoginResponse(Long id, String username, String fullName,
                            String role, boolean mustChangePassword) {

    public static LoginResponse from(AppUser u) {
        return new LoginResponse(
                u.getId(),
                u.getUsername(),
                u.getFullName(),
                u.getRole().name(),
                u.isMustChangePassword());
    }
}
