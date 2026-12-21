package et.edu.dbu.ugsmcs.audit.dto;

import et.edu.dbu.ugsmcs.audit.entity.AuditLog;
import java.time.Instant;

public record AuditLogResponse(Long id, String username, String actionType, String affectedRecord,
                               String recordId, String oldValue, String newValue, Instant actionDate,
                               String description) {

    public static AuditLogResponse from(AuditLog a) {
        return new AuditLogResponse(a.getId(), a.getActor(), a.getActionType(),
                a.getAffectedRecord(), a.getRecordId(), a.getOldValue(), a.getNewValue(),
                a.getActionDate(), a.getDescription());
    }
}
