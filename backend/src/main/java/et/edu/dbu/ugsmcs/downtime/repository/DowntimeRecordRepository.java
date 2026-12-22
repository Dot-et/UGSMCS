package et.edu.dbu.ugsmcs.downtime.repository;

import et.edu.dbu.ugsmcs.downtime.entity.DowntimeApprovalStatus;
import et.edu.dbu.ugsmcs.downtime.entity.DowntimeRecord;
import et.edu.dbu.ugsmcs.downtime.entity.ReconciliationStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DowntimeRecordRepository extends JpaRepository<DowntimeRecord, Long> {

    Optional<DowntimeRecord> findByDowntimeReferenceNo(String ref);

    List<DowntimeRecord> findByApprovalStatusOrderByOriginalDateTimeDesc(DowntimeApprovalStatus status);

    List<DowntimeRecord> findByReconciliationStatusOrderByOriginalDateTimeDesc(ReconciliationStatus status);

    List<DowntimeRecord> findByOfficerIdOrderByOriginalDateTimeDesc(String officerId);
}
