package et.edu.dbu.ugsmcs.authorization.dto;

import jakarta.validation.constraints.NotNull;

public record AuthorizationRuleRequest(@NotNull Boolean authorizationRequired) {
}