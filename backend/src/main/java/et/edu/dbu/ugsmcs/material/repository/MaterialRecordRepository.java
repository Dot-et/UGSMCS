package et.edu.dbu.ugsmcs.material.repository;

import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaterialRecordRepository extends JpaRepository<MaterialRecord, Long> {

    boolean existsBySerialNumber(String serialNumber);

    boolean existsByAssetTag(String assetTag);

    /** Row lock used by the gate so two officers cannot move the same device at once (DBR concurrency rule). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MaterialRecord m where m.id = :id")
    Optional<MaterialRecord> findByIdForUpdate(@Param("id") Long id);

    List<MaterialRecord> findByApprovalStatusOrderByIdDesc(ApprovalStatus approvalStatus, Pageable pageable);

    @Query("select m from MaterialRecord m where lower(coalesce(m.serialNumber, '')) like lower(concat('%', :q, '%')) "
            + "or lower(coalesce(m.assetTag, '')) like lower(concat('%', :q, '%')) "
            + "or lower(m.brand) like lower(concat('%', :q, '%')) "
            + "or lower(m.model) like lower(concat('%', :q, '%')) "
            + "order by m.id desc")
    List<MaterialRecord> search(@Param("q") String q, Pageable pageable);

    /** Materials owned by a person. */
    @Query("select m from MaterialRecord m where m.ownerPerson.id = :personId order by m.id desc")
    List<MaterialRecord> findByOwnerPersonIdOrderByIdDesc(@Param("personId") Long personId);
}
