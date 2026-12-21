package et.edu.dbu.ugsmcs.transaction.dto;

import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionSource;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import java.time.Instant;

public record TransactionResponse(Long id, Long materialId, String material, TransactionType type,
                                  TransactionStatus status, BlockReason blockReason, TransactionSource source,
                                  String person, String entity, String carrier, String performedBy,
                                  Instant transactionTime, boolean identifierChecked,
                                  boolean identifierConfirmed, String notes) {

    /** Call inside a transaction: person, entity and material are loaded lazily. */
    public static TransactionResponse from(MaterialTransaction t) {
        Long materialId = t.getMaterial() == null ? t.getRequestedMaterialId() : t.getMaterial().getId();
        String material = t.getMaterial() == null ? null
                : t.getMaterial().getBrand() + " " + t.getMaterial().getModel()
                + (t.getMaterial().getSerialNumber() == null ? "" : " (" + t.getMaterial().getSerialNumber() + ")");
        return new TransactionResponse(t.getId(), materialId, material, t.getType(), t.getStatus(),
                t.getBlockReason(), t.getSource(),
                t.getPerson() == null ? null : t.getPerson().getFullName(),
                t.getEntity() == null ? null : t.getEntity().getName(),
                t.getCarrier() == null ? null : t.getCarrier().getFullName(),
                t.getPerformedBy(), t.getTransactionTime(), t.isIdentifierChecked(),
                t.isIdentifierConfirmed(), t.getNotes());
    }
}