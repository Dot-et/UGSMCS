package et.edu.dbu.ugsmcs.downtime.dto;

import et.edu.dbu.ugsmcs.downtime.entity.DowntimeApprovalStatus;
import et.edu.dbu.ugsmcs.downtime.entity.DowntimeRecord;
import et.edu.dbu.ugsmcs.downtime.entity.ReconciliationStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import java.time.Instant;

public record DowntimeRecordResponse(Long id, String downtimeReferenceNo,
                                     Long materialId, TransactionType movementType,
                                     String officerId, Instant originalDateTime, String notes,
                                     DowntimeApprovalStatus approvalStatus, String approvedBy,
                                     Instant approvedAt, ReconciliationStatus reconciliationStatus,
                                     String reconciledBy, Instant reconciledAt,
                                     String reconciliationNote) {

    public static DowntimeRecordResponse from(DowntimeRecord d) {
        return new DowntimeRecordResponse(d.getId(), d.getDowntimeReferenceNo(),
                d.getMaterial() == null ? null : d.getMaterial().getId(),
                d.getMovementType(), d.getOfficerId(), d.getOriginalDateTime(), d.getNotes(),
                d.getApprovalStatus(), d.getApprovedBy(), d.getApprovedAt(),
                d.getReconciliationStatus(), d.getReconciledBy(), d.getReconciledAt(),
                d.getReconciliationNote());
    }
}
