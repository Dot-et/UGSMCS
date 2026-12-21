package et.edu.dbu.ugsmcs.person.repository;

import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PersonRepository extends JpaRepository<Person, Long> {

    boolean existsByPersonTypeAndIdentificationNumber(PersonType personType, String identificationNumber);

    @Query("select p from Person p where lower(p.fullName) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(p.identificationNumber, '')) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(p.guestId, '')) like lower(concat('%', :q, '%')) "
            + "order by p.fullName")
    List<Person> search(@Param("q") String q, Pageable pageable);
}