package et.edu.dbu.ugsmcs.auth.service;

import et.edu.dbu.ugsmcs.auth.entity.AppUser;
import et.edu.dbu.ugsmcs.auth.entity.Role;
import et.edu.dbu.ugsmcs.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * FR-3.1.21: initial Administrator account created at installation.
 * Only runs on an empty app_user table.
 */
@Component
public class AdminBootstrapRunner implements CommandLineRunner {

    private final UserRepository repository;
    private final PasswordEncoder encoder;

    @Value("${ADMIN_USERNAME:admin}")
    private String adminUsername;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    public AdminBootstrapRunner(UserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            System.err.println(
                "[UGSMCS] No admin created. Set ADMIN_PASSWORD in backend/.env");
            return;
        }
        AppUser admin = new AppUser(
                adminUsername,
                encoder.encode(adminPassword),
                "System Administrator",
                Role.ADMINISTRATOR,
                true);
        repository.save(admin);
        System.out.println("[UGSMCS] Initial Administrator created: " + adminUsername);
    }
}
