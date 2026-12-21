package et.edu.dbu.ugsmcs.audit.repository;

import et.edu.dbu.ugsmcs.audit.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
