package et.edu.dbu.ugsmcs.authorization.controller;

import et.edu.dbu.ugsmcs.authorization.dto.AuthorizationRuleRequest;
import et.edu.dbu.ugsmcs.authorization.dto.AuthorizationRuleResponse;
import et.edu.dbu.ugsmcs.authorization.service.AuthorizationRuleService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
/** Authorization rule REST endpoints. */
public class AuthorizationRuleController {

    private final AuthorizationRuleService service;

    public AuthorizationRuleController(AuthorizationRuleService service) {
        this.service = service;
    }

    @GetMapping("/api/authorization-rules")
    public List<AuthorizationRuleResponse> list() {
        return service.findAll();
    }

    @GetMapping("/api/authorization-rules/{categoryId}")
    public AuthorizationRuleResponse get(@PathVariable Long categoryId) {
        return service.findByCategory(categoryId);
    }

    @PutMapping("/api/admin/authorization-rules/{categoryId}")
    public AuthorizationRuleResponse update(@PathVariable Long categoryId,
                                            @Valid @RequestBody AuthorizationRuleRequest request,
                                            Authentication authentication) {
        return service.setRequired(categoryId, request.authorizationRequired(), authentication.getName());
    }
}
