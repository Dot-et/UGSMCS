package et.edu.dbu.ugsmcs.person.entity;

import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "person", uniqueConstraints = @UniqueConstraint(columnNames = {"person_type", "identification_number"}))
public class Person extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "person_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "person_type", nullable = false, length = 20)
    private PersonType personType;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    /** Student ID or Staff ID. Empty for guests. */
    @Column(name = "identification_number", length = 50)
    private String identificationNumber;

    /** System generated, guests only. */
    @Column(name = "guest_id", unique = true, length = 20)
    private String guestId;

    @Column(name = "identity_document_type", length = 50)
    private String identityDocumentType;

    @Column(name = "identity_document_number", length = 50)
    private String identityDocumentNumber;

    @Column(name = "phone", length = 30)
    private String phone;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    /** FR-3.2.11 / FR-3.2.19 ? path to the person photograph on disk. Nullable. */
    @Column(name = "photograph_reference", length = 255)
    private String photographReference;

    protected Person() {
        // required by JPA
    }

    public Person(PersonType personType, String fullName, String identificationNumber, String phone, String createdBy) {
        this.personType = personType;
        this.fullName = fullName;
        this.identificationNumber = identificationNumber;
        this.phone = phone;
        this.createdBy = createdBy;
    }

    /** Called once the database has given the person an id. */
    public void assignGuestId() {
        this.guestId = String.format("G%06d", id);
    }

    public Long getId() { return id; }
    public PersonType getPersonType() { return personType; }
    public String getFullName() { return fullName; }
    public String getIdentificationNumber() { return identificationNumber; }
    public String getGuestId() { return guestId; }
    public String getIdentityDocumentType() { return identityDocumentType; }
    public String getIdentityDocumentNumber() { return identityDocumentNumber; }
    public String getPhone() { return phone; }
    public boolean isActive() { return active; }
    public String getCreatedBy() { return createdBy; }
    public String getPhotographReference() { return photographReference; }

    public void setPhotographReference(String photographReference) { this.photographReference = photographReference; }

    public void setFullName(String fullName) { this.fullName = fullName; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setActive(boolean active) { this.active = active; }
    public void setIdentityDocumentType(String identityDocumentType) { this.identityDocumentType = identityDocumentType; }
    public void setIdentityDocumentNumber(String identityDocumentNumber) { this.identityDocumentNumber = identityDocumentNumber; }

    /**
     * FR-3.12.10: apply an Administrator-approved Change Request to the
     * identification number. Only ChangeRequestService should call this ?
     * the restricted-field rule means this field is immutable by any other
     * path. The method name makes that intent explicit.
     */
    public void applyApprovedIdentificationChange(String newIdentificationNumber) {
        this.identificationNumber = newIdentificationNumber;
    }
}

