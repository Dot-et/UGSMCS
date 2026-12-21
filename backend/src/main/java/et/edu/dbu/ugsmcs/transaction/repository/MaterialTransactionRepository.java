package et.edu.dbu.ugsmcs.transaction.repository;

import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialTransactionRepository extends JpaRepository<MaterialTransaction, Long> {

    @Query("select t from MaterialTransaction t where t.material.id = :materialId order by t.transactionTime desc")
    List<MaterialTransaction> findByMaterial(@Param("materialId") Long materialId, Pageable pageable);

    /** FR-3.10.8: search by person (as owner or as carrier for entity-owned material). */
    @Query("select t from MaterialTransaction t " +
           "where (t.person is not null and t.person.id = :personId) " +
           "   or (t.carrier is not null and t.carrier.id = :personId) " +
           "order by t.transactionTime desc")
    List<MaterialTransaction> findByPersonIdOrCarrierId(@Param("personId") Long personId, Pageable pageable);
}
