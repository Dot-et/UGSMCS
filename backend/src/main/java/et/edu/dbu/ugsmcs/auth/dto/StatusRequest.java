package et.edu.dbu.ugsmcs.auth.dto;

import et.edu.dbu.ugsmcs.auth.entity.AccountStatus;
import jakarta.validation.constraints.NotNull;

public record StatusRequest(@NotNull AccountStatus status) {
}