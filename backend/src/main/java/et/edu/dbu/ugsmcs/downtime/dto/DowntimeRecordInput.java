package et.edu.dbu.ugsmcs.downtime.dto;

import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record DowntimeRecordInput(
        @NotBlank @Size(max = 50) String downtimeReferenceNo,
        @NotNull Long materialId,
        @NotNull TransactionType movementType,
        @NotNull Instant originalDateTime,
        @Size(max = 500) String notes) {
}
