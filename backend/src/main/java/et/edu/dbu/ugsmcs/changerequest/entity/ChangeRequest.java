package et.edu.dbu.ugsmcs.changerequest.entity;

import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Change Request entity (SRS ?6.2.10).
 *
 * FR-3.12.8: Security Officer submits a Change Request for restricted
 * information (a Person's identification number, or a Material Record's
 * ownership type, owner, or category).
 * FR-3.12.9: Admin reviews pending Change Requests.
 * FR-3.12.10: Admin approves or rejects; the change applies only on approval.
 * FR-3.12.12: Each request and decision is written to the Audit Log.
 */
@Entity
@Table(name = "change_request")
public class ChangeRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "request_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 40)
    private RequestType requestType;

    /** "PERSON" or "MATERIAL" */
    @Column(name = "record_type", nullable = false, length = 20)
    private String recordType;

    @Column(name = "record_id", nullable = false)
    private Long recordId;

    /** The field name to change, e.g. "identificationNumber" or "category". */
    @Column(name = "field_name", nullable = false, length = 60)
    private String fieldName;

    /** New value, as a string (Long IDs are parsed at apply time). */
    @Column(name = "proposed_value", nullable = false, length = 200)
    private String proposedValue;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "requested_by", nullable = false, length = 50)
    private String requestedBy;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RequestStatus status = RequestStatus.PENDING;

    @Column(name = "decided_by", length = 50)
    private String decidedBy;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_note", length = 500)
    private String decisionNote;

    protected ChangeRequest() {
        // required by JPA
    }

    public ChangeRequest(RequestType requestType, String recordType, Long recordId,
                         String fieldName, String proposedValue, String reason,
                         String requestedBy) {
        this.requestType = requestType;
        this.recordType = recordType;
        this.recordId = recordId;
        this.fieldName = fieldName;
        this.proposedValue = proposedValue;
        this.reason = reason;
        this.requestedBy = requestedBy;
        this.requestedAt = Instant.now();
        this.status = RequestStatus.PENDING;
    }

    public Long getId() { return id; }
    public RequestType getRequestType() { return requestType; }
    public String getRecordType() { return recordType; }
    public Long getRecordId() { return recordId; }
    public String getFieldName() { return fieldName; }
    public String getProposedValue() { return proposedValue; }
    public String getReason() { return reason; }
    public String getRequestedBy() { return requestedBy; }
    public Instant getRequestedAt() { return requestedAt; }
    public RequestStatus getStatus() { return status; }
    public String getDecidedBy() { return decidedBy; }
    public Instant getDecidedAt() { return decidedAt; }
    public String getDecisionNote() { return decisionNote; }

    public void setStatus(RequestStatus status) { this.status = status; }
    public void setDecidedBy(String decidedBy) { this.decidedBy = decidedBy; }
    public void setDecidedAt(Instant decidedAt) { this.decidedAt = decidedAt; }
    public void setDecisionNote(String decisionNote) { this.decisionNote = decisionNote; }
}
