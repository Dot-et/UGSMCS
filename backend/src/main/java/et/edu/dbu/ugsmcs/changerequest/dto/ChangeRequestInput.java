package et.edu.dbu.ugsmcs.changerequest.dto;

import et.edu.dbu.ugsmcs.changerequest.entity.RequestType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeRequestInput(
        @NotNull RequestType requestType,
        @NotBlank @Size(max = 20) String recordType,
        @NotNull Long recordId,
        @NotBlank @Size(max = 60) String fieldName,
        @NotBlank @Size(max = 200) String proposedValue,
        @NotBlank @Size(max = 500) String reason) {
}
