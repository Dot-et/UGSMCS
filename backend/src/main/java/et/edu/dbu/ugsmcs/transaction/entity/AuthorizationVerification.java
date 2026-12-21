package et.edu.dbu.ugsmcs.transaction.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;

/** Proof that an officer checked the paper authorization before an exit (UC-07). */
@Entity
@Immutable
@Table(name = "authorization_verification")
public class AuthorizationVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "verification_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private MaterialTransaction transaction;

    @Column(name = "document_number", nullable = false, length = 100)
    private String documentNumber;

    @Column(name = "verified_by", nullable = false, length = 50)
    private String verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;

    @Column(name = "notes", length = 500)
    private String notes;

    protected AuthorizationVerification() {
        // required by JPA
    }

    public AuthorizationVerification(MaterialTransaction transaction, String documentNumber, String verifiedBy,
                                     Instant verifiedAt, String notes) {
        this.transaction = transaction;
        this.documentNumber = documentNumber;
        this.verifiedBy = verifiedBy;
        this.verifiedAt = verifiedAt;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public MaterialTransaction getTransaction() { return transaction; }
    public String getDocumentNumber() { return documentNumber; }
    public String getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public String getNotes() { return notes; }
}