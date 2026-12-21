package et.edu.dbu.ugsmcs.transaction.dto;

import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;

public record GateResult(TransactionStatus status, BlockReason blockReason, String message,
                         Long transactionId, CurrentStatus currentStatus) {
}