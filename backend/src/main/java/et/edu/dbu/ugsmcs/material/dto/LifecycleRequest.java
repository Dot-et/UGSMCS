package et.edu.dbu.ugsmcs.material.dto;

import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import jakarta.validation.constraints.NotNull;

public record LifecycleRequest(@NotNull LifecycleStatus lifecycleStatus) {
}