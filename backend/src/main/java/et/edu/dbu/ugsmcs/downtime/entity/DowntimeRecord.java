package et.edu.dbu.ugsmcs.downtime.entity;

import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "downtime_record",
       uniqueConstraints = @UniqueConstraint(columnNames = "downtime_reference_no"))
public class DowntimeRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "downtime_record_id")
    private Long id;

    @Column(name = "downtime_reference_no", nullable = false, length = 50)
    private String downtimeReferenceNo;

    @ManyToOne
    @JoinColumn(name = "material_id")
    private MaterialRecord material;

    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type", nullable = false, length = 10)
    private TransactionType movementType;

    @Column(name = "officer_id", nullable = false, length = 50)
    private String officerId;

    @Column(name = "original_date_time", nullable = false)
    private Instant originalDateTime;

    @Column(name = "notes", length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 20)
    private DowntimeApprovalStatus approvalStatus = DowntimeApprovalStatus.PENDING;

    @Column(name = "approved_by", length = 50)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "reconciliation_status", nullable = false, length = 20)
    private ReconciliationStatus reconciliationStatus = ReconciliationStatus.PENDING;

    @Column(name = "reconciled_by", length = 50)
    private String reconciledBy;

    @Column(name = "reconciled_at")
    private Instant reconciledAt;

    @Column(name = "reconciliation_note", length = 500)
    private String reconciliationNote;

    protected DowntimeRecord() {
    }

    public DowntimeRecord(String downtimeReferenceNo, MaterialRecord material,
                          TransactionType movementType, String officerId,
                          Instant originalDateTime, String notes) {
        this.downtimeReferenceNo = downtimeReferenceNo;
        this.material = material;
        this.movementType = movementType;
        this.officerId = officerId;
        this.originalDateTime = originalDateTime;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public String getDowntimeReferenceNo() { return downtimeReferenceNo; }
    public MaterialRecord getMaterial() { return material; }
    public TransactionType getMovementType() { return movementType; }
    public String getOfficerId() { return officerId; }
    public Instant getOriginalDateTime() { return originalDateTime; }
    public String getNotes() { return notes; }
    public DowntimeApprovalStatus getApprovalStatus() { return approvalStatus; }
    public String getApprovedBy() { return approvedBy; }
    public Instant getApprovedAt() { return approvedAt; }
    public ReconciliationStatus getReconciliationStatus() { return reconciliationStatus; }
    public String getReconciledBy() { return reconciledBy; }
    public Instant getReconciledAt() { return reconciledAt; }
    public String getReconciliationNote() { return reconciliationNote; }

    public void setApprovalStatus(DowntimeApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
    public void setReconciliationStatus(ReconciliationStatus reconciliationStatus) { this.reconciliationStatus = reconciliationStatus; }
    public void setReconciledBy(String reconciledBy) { this.reconciledBy = reconciledBy; }
    public void setReconciledAt(Instant reconciledAt) { this.reconciledAt = reconciledAt; }
    public void setReconciliationNote(String reconciliationNote) { this.reconciliationNote = reconciliationNote; }
}
