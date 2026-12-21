package et.edu.dbu.ugsmcs.material.entity;

import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.shared.entity.BaseEntity;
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

/** One physical device = one record, quantity always 1 (SRS v2.1). */
@Entity
@Table(name = "material_record")
public class MaterialRecord extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "material_id")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "equipment_type", nullable = false, length = 30)
    private EquipmentType equipmentType;

    @Column(name = "brand", nullable = false, length = 100)
    private String brand;

    @Column(name = "model", nullable = false, length = 100)
    private String model;

    @Column(name = "serial_number", unique = true, length = 100)
    private String serialNumber;

    @Column(name = "asset_tag", unique = true, length = 100)
    private String assetTag;

    @ManyToOne(optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private MaterialCategory category;

    @Enumerated(EnumType.STRING)
    @Column(name = "ownership_type", nullable = false, length = 30)
    private OwnershipType ownershipType;

    @ManyToOne
    @JoinColumn(name = "person_id")
    private Person ownerPerson;

    @ManyToOne
    @JoinColumn(name = "entity_id")
    private ResponsibleEntity ownerEntity;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "alternative_description", length = 500)
    private String alternativeDescription;

    @Column(name = "quantity", nullable = false)
    private int quantity = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "current_status", nullable = false, length = 20)
    private CurrentStatus currentStatus = CurrentStatus.OUTSIDE;

    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_status", nullable = false, length = 20)
    private LifecycleStatus lifecycleStatus = LifecycleStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 20)
    private ApprovalStatus approvalStatus = ApprovalStatus.PENDING;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_by", nullable = false, length = 50)
    private String createdBy;

    @Column(name = "approved_by", length = 50)
    private String approvedBy;

    protected MaterialRecord() {
        // required by JPA
    }

    public MaterialRecord(EquipmentType equipmentType, String brand, String model, MaterialCategory category,
                          OwnershipType ownershipType, String createdBy) {
        this.equipmentType = equipmentType;
        this.brand = brand;
        this.model = model;
        this.category = category;
        this.ownershipType = ownershipType;
        this.createdBy = createdBy;
    }

    /** Derived, never stored: INSIDE = 1, OUTSIDE = 0. */
    public int getAvailableQuantity() {
        return currentStatus == CurrentStatus.INSIDE ? quantity : 0;
    }

    public Long getId() { return id; }
    public EquipmentType getEquipmentType() { return equipmentType; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public String getSerialNumber() { return serialNumber; }
    public String getAssetTag() { return assetTag; }
    public MaterialCategory getCategory() { return category; }
    public OwnershipType getOwnershipType() { return ownershipType; }
    public Person getOwnerPerson() { return ownerPerson; }
    public ResponsibleEntity getOwnerEntity() { return ownerEntity; }
    public String getDescription() { return description; }
    public String getAlternativeDescription() { return alternativeDescription; }
    public int getQuantity() { return quantity; }
    public CurrentStatus getCurrentStatus() { return currentStatus; }
    public LifecycleStatus getLifecycleStatus() { return lifecycleStatus; }
    public ApprovalStatus getApprovalStatus() { return approvalStatus; }
    public boolean isActive() { return active; }
    public String getCreatedBy() { return createdBy; }
    public String getApprovedBy() { return approvedBy; }

    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }
    public void setAssetTag(String assetTag) { this.assetTag = assetTag; }
    public void setOwnerPerson(Person ownerPerson) { this.ownerPerson = ownerPerson; }
    public void setOwnerEntity(ResponsibleEntity ownerEntity) { this.ownerEntity = ownerEntity; }
    public void setDescription(String description) { this.description = description; }
    public void setAlternativeDescription(String alternativeDescription) { this.alternativeDescription = alternativeDescription; }
    public void setCurrentStatus(CurrentStatus currentStatus) { this.currentStatus = currentStatus; }
    public void setLifecycleStatus(LifecycleStatus lifecycleStatus) { this.lifecycleStatus = lifecycleStatus; }
    public void setApprovalStatus(ApprovalStatus approvalStatus) { this.approvalStatus = approvalStatus; }
    public void setActive(boolean active) { this.active = active; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }

    /**
     * FR-3.12.10: apply an Administrator-approved Change Request to the
     * ownership type. Only ChangeRequestService should call this.
     */
    public void applyApprovedOwnershipTypeChange(OwnershipType newOwnershipType) {
        this.ownershipType = newOwnershipType;
    }

    /**
     * FR-3.12.10: apply an Administrator-approved Change Request to the
     * category. Only ChangeRequestService should call this.
     */
    public void applyApprovedCategoryChange(MaterialCategory newCategory) {
        this.category = newCategory;
    }
}
