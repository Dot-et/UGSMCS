package et.edu.dbu.ugsmcs.person.repository;

import et.edu.dbu.ugsmcs.person.entity.PersonVerification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonVerificationRepository extends JpaRepository<PersonVerification, Long> {
}