package et.edu.dbu.ugsmcs.audit.service;

import et.edu.dbu.ugsmcs.audit.dto.AuditLogResponse;
import et.edu.dbu.ugsmcs.audit.entity.AuditLog;
import et.edu.dbu.ugsmcs.audit.repository.AuditLogRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Audit Service (FR-3.11.*).
 *
 * record(...) uses MANDATORY propagation: the caller must already be
 * inside a transaction, so a business change and its audit row commit
 * or roll back together (FR-3.11.13).
 */
@Service
/** Audit logging service (FR-3.11). */
public class AuditService {

    private final AuditLogRepository repository;

    public AuditService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String actor, String actionType, String affectedRecord,
                       Object recordId, String oldValue, String newValue,
                       String description) {
        repository.save(AuditLog.of(actor, actionType, affectedRecord,
                String.valueOf(recordId), oldValue, newValue, description));
    }

    /**
     * FR-3.11.8: latest audit records, paginated, newest first.
     */
    @Transactional(readOnly = true)
    public List<AuditLogResponse> latest(int page, int size) {
        PageRequest pageRequest = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "actionDate"));
        return repository.findAll(pageRequest).stream()
                .map(AuditLogResponse::from)
                .toList();
    }
}

