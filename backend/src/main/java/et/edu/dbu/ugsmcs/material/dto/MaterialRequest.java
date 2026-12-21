package et.edu.dbu.ugsmcs.material.dto;

import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MaterialRequest(
        @NotNull EquipmentType equipmentType,
        @NotBlank @Size(max = 100) String brand,
        @NotBlank @Size(max = 100) String model,
        @Size(max = 100) String serialNumber,
        @Size(max = 100) String assetTag,
        @NotNull Long categoryId,
        @NotNull OwnershipType ownershipType,
        Long personId,
        Long entityId,
        @Size(max = 500) String description,
        @Size(max = 500) String alternativeDescription,
        CurrentStatus initialStatus) {
}