package et.edu.dbu.ugsmcs.person.repository;

import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResponsibleEntityRepository extends JpaRepository<ResponsibleEntity, Long> {

    boolean existsByName(String name);
}