package et.edu.dbu.ugsmcs.transaction.entity;

import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Entry/exit history. Immutable: it can be inserted but never changed through the application. */
@Entity
@Immutable
@Table(name = "material_transaction")
public class MaterialTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "transaction_id")
    private Long id;

    /** Empty when the scanned record does not exist (RECORD_NOT_FOUND). */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_id")
    private MaterialRecord material;

    @Column(name = "requested_material_id")
    private Long requestedMaterialId;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_type", nullable = false, length = 10)
    private TransactionType type;

    @Enumerated(EnumType.STRING)
    @Column(name = "transaction_status", nullable = false, length = 10)
    private TransactionStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "block_reason", length = 30)
    private BlockReason blockReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 10)
    private TransactionSource source;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "person_id")
    private Person person;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entity_id")
    private ResponsibleEntity entity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "carrier_person_id")
    private Person carrier;

    @Column(name = "performed_by", nullable = false, length = 50)
    private String performedBy;

    @Column(name = "transaction_time", nullable = false)
    private Instant transactionTime;

    @Column(name = "identifier_checked", nullable = false)
    private boolean identifierChecked;

    @Column(name = "identifier_confirmed", nullable = false)
    private boolean identifierConfirmed;

    @Column(name = "notes", length = 500)
    private String notes;

    /** FR-3.15.8: link to the downtime record this transaction reconciled. */
    @Column(name = "downtime_reference_no", unique = true, length = 50)
    private String downtimeReferenceNo;

    protected MaterialTransaction() {
        // required by JPA
    }

    private MaterialTransaction(MaterialRecord material, Long requestedMaterialId, TransactionType type,
                                TransactionStatus status, BlockReason blockReason, TransactionSource source,
                                Person person, ResponsibleEntity entity, Person carrier, String performedBy,
                                Instant transactionTime, boolean identifierChecked, boolean identifierConfirmed,
                                String notes) {
        this.material = material;
        this.requestedMaterialId = requestedMaterialId;
        this.type = type;
        this.status = status;
        this.blockReason = blockReason;
        this.source = source;
        this.person = person;
        this.entity = entity;
        this.carrier = carrier;
        this.performedBy = performedBy;
        this.transactionTime = transactionTime;
        this.identifierChecked = identifierChecked;
        this.identifierConfirmed = identifierConfirmed;
        this.notes = notes;
    }

    public static MaterialTransaction gate(MaterialRecord material, Long requestedMaterialId, TransactionType type,
                                           TransactionStatus status, BlockReason blockReason, Person person,
                                           ResponsibleEntity entity, Person carrier, String performedBy,
                                           Instant time, boolean identifierChecked, boolean identifierConfirmed,
                                           String notes) {
        return new MaterialTransaction(material, requestedMaterialId, type, status, blockReason,
                TransactionSource.GATE, person, entity, carrier, performedBy, time,
                identifierChecked, identifierConfirmed, notes);
    }

    /** The opening entry created when an INSIDE record is approved. */
    public static MaterialTransaction opening(MaterialRecord material, String performedBy, Instant time) {
        return new MaterialTransaction(material, material.getId(), TransactionType.ENTRY,
                TransactionStatus.SUCCESS, null, TransactionSource.OPENING, material.getOwnerPerson(),
                material.getOwnerEntity(), null, performedBy, time, false, false, "Opening entry");
    }

    public Long getId() { return id; }
    public MaterialRecord getMaterial() { return material; }
    public Long getRequestedMaterialId() { return requestedMaterialId; }
    public TransactionType getType() { return type; }
    public TransactionStatus getStatus() { return status; }
    public BlockReason getBlockReason() { return blockReason; }
    public TransactionSource getSource() { return source; }
    public Person getPerson() { return person; }
    public ResponsibleEntity getEntity() { return entity; }
    public Person getCarrier() { return carrier; }
    public String getPerformedBy() { return performedBy; }
    public Instant getTransactionTime() { return transactionTime; }
    public boolean isIdentifierChecked() { return identifierChecked; }
    public boolean isIdentifierConfirmed() { return identifierConfirmed; }
    public String getNotes() { return notes; }
    public String getDowntimeReferenceNo() { return downtimeReferenceNo; }

    public void setDowntimeReferenceNo(String downtimeReferenceNo) { this.downtimeReferenceNo = downtimeReferenceNo; }
}
