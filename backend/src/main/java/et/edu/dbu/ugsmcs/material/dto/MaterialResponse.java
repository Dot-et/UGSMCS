package et.edu.dbu.ugsmcs.material.dto;

import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;

public record MaterialResponse(Long id, EquipmentType equipmentType, String brand, String model,
                               String serialNumber, String assetTag, Long categoryId, String categoryName,
                               OwnershipType ownershipType, Long personId, String personName,
                               Long entityId, String entityName, String description,
                               String alternativeDescription, int quantity, int availableQuantity,
                               CurrentStatus currentStatus, LifecycleStatus lifecycleStatus,
                               ApprovalStatus approvalStatus, boolean active) {

    public static MaterialResponse from(MaterialRecord m) {
        return new MaterialResponse(m.getId(), m.getEquipmentType(), m.getBrand(), m.getModel(),
                m.getSerialNumber(), m.getAssetTag(), m.getCategory().getId(), m.getCategory().getName(),
                m.getOwnershipType(),
                m.getOwnerPerson() == null ? null : m.getOwnerPerson().getId(),
                m.getOwnerPerson() == null ? null : m.getOwnerPerson().getFullName(),
                m.getOwnerEntity() == null ? null : m.getOwnerEntity().getId(),
                m.getOwnerEntity() == null ? null : m.getOwnerEntity().getName(),
                m.getDescription(), m.getAlternativeDescription(), m.getQuantity(), m.getAvailableQuantity(),
                m.getCurrentStatus(), m.getLifecycleStatus(), m.getApprovalStatus(), m.isActive());
    }
}