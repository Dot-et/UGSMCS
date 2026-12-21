package et.edu.dbu.ugsmcs.transaction.repository;

import et.edu.dbu.ugsmcs.transaction.entity.AuthorizationVerification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthorizationVerificationRepository extends JpaRepository<AuthorizationVerification, Long> {
}