package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import java.util.Optional;

/** The validation order of FR-3.8.16. Pure logic with no database, so it is easy to test. */
public final class GateRules {

    private GateRules() {
    }

    public static Optional<BlockReason> firstBlockReason(MaterialRecord material, TransactionType type,
                                                         Long personId, Long entityId,
                                                         boolean identifierConfirmed) {
        if (material == null) {
            return Optional.of(BlockReason.RECORD_NOT_FOUND);
        }
        if (!material.isActive()) {
            return Optional.of(BlockReason.RECORD_INACTIVE);
        }
        if (material.getApprovalStatus() != ApprovalStatus.APPROVED) {
            return Optional.of(BlockReason.NOT_APPROVED);
        }
        if (material.getLifecycleStatus() != LifecycleStatus.ACTIVE) {
            return Optional.of(BlockReason.LIFECYCLE_RESTRICTED);
        }
        if (!identifierConfirmed) {
            return Optional.of(BlockReason.IDENTIFIER_MISMATCH);
        }
        if (!ownerMatches(material, personId, entityId)) {
            return Optional.of(BlockReason.OWNER_MISMATCH);
        }
        if (type == TransactionType.ENTRY && material.getCurrentStatus() == CurrentStatus.INSIDE) {
            return Optional.of(BlockReason.ALREADY_INSIDE);
        }
        if (type == TransactionType.EXIT && material.getCurrentStatus() == CurrentStatus.OUTSIDE) {
            return Optional.of(BlockReason.ALREADY_OUTSIDE);
        }
        return Optional.empty();
    }

    private static boolean ownerMatches(MaterialRecord material, Long personId, Long entityId) {
        if (material.getOwnerPerson() != null) {
            return personId != null && personId.equals(material.getOwnerPerson().getId());
        }
        if (material.getOwnerEntity() != null) {
            return entityId != null && entityId.equals(material.getOwnerEntity().getId());
        }
        return false;
    }
}
