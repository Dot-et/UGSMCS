package et.edu.dbu.ugsmcs.person.entity;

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

/** Evidence that an officer checked a person's identity (at registration or at the gate). */
@Entity
@Table(name = "person_verification")
public class PersonVerification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "verification_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;

    @Enumerated(EnumType.STRING)
    @Column(name = "method", nullable = false, length = 30)
    private VerificationMethod method;

    @Enumerated(EnumType.STRING)
    @Column(name = "context", nullable = false, length = 20)
    private VerificationContext context;

    @Column(name = "verified_by", nullable = false, length = 50)
    private String verifiedBy;

    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;

    @Column(name = "transaction_id")
    private Long transactionId;

    protected PersonVerification() {
        // required by JPA
    }

    public PersonVerification(Person person, VerificationMethod method, VerificationContext context,
                              String verifiedBy, Instant verifiedAt, Long transactionId) {
        this.person = person;
        this.method = method;
        this.context = context;
        this.verifiedBy = verifiedBy;
        this.verifiedAt = verifiedAt;
        this.transactionId = transactionId;
    }

    public Long getId() { return id; }
    public Person getPerson() { return person; }
    public VerificationMethod getMethod() { return method; }
    public VerificationContext getContext() { return context; }
    public String getVerifiedBy() { return verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public Long getTransactionId() { return transactionId; }
}