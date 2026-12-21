package et.edu.dbu.ugsmcs.authorization.dto;

import et.edu.dbu.ugsmcs.authorization.entity.AuthorizationRule;

public record AuthorizationRuleResponse(Long categoryId, String categoryName, boolean authorizationRequired) {

    public static AuthorizationRuleResponse from(AuthorizationRule r) {
        return new AuthorizationRuleResponse(r.getCategory().getId(), r.getCategory().getName(),
                r.isAuthorizationRequired());
    }
}