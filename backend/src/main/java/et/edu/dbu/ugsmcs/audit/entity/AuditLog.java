package et.edu.dbu.ugsmcs.audit.entity;

import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Audit Log (SRS 6.2.11, FR-3.11.*).
 * Minimal fields now; extended in the full audit module step.
 */
@Entity
@Table(name = "audit_log")
public class AuditLog extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long id;

    @Column(name = "actor", nullable = false, length = 64)
    private String actor;

    @Column(name = "action_type", nullable = false, length = 64)
    private String actionType;

    @Column(name = "affected_record", nullable = false, length = 64)
    private String affectedRecord;

    @Column(name = "record_id", nullable = false, length = 128)
    private String recordId;

    @Column(name = "old_value", length = 2000)
    private String oldValue;

    @Column(name = "new_value", length = 2000)
    private String newValue;

    @Column(name = "action_date", nullable = false)
    private Instant actionDate;

    @Column(name = "description", length = 2000)
    private String description;

    protected AuditLog() {
    }

    public static AuditLog of(String actor, String actionType, String affectedRecord,
                              String recordId, String oldValue, String newValue,
                              String description) {
        AuditLog log = new AuditLog();
        log.actor = actor;
        log.actionType = actionType;
        log.affectedRecord = affectedRecord;
        log.recordId = String.valueOf(recordId);
        log.oldValue = oldValue;
        log.newValue = newValue;
        log.description = description;
        log.actionDate = Instant.now();
        return log;
    }

    public Long getId() { return id; }
    public String getActor() { return actor; }
    public String getActionType() { return actionType; }
    public String getAffectedRecord() { return affectedRecord; }
    public String getRecordId() { return recordId; }
    public String getOldValue() { return oldValue; }
    public String getNewValue() { return newValue; }
    public Instant getActionDate() { return actionDate; }
    public String getDescription() { return description; }
}
