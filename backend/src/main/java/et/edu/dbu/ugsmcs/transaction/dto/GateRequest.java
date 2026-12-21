package et.edu.dbu.ugsmcs.transaction.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * One gate action. The officer confirms the identity check and the physical identifier check.
 * personId = owner presenting the material; entityId + carrierPersonId = a university material
 * carried by a person on behalf of a responsible entity.
 */
public record GateRequest(
        @NotNull Long materialId,
        Long personId,
        Long entityId,
        Long carrierPersonId,
        boolean identityVerified,
        boolean identifierConfirmed,
        Boolean authorizationVerified,
        @Size(max = 100) String authorizationDocumentNumber,
        @Size(max = 300) String notes) {
}