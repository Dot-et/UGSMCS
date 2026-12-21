package et.edu.dbu.ugsmcs.material.dto;

import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record StatusCorrectionRequest(@NotNull CurrentStatus currentStatus, @NotBlank @Size(max = 300) String reason) {
}