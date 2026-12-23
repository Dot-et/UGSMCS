package et.edu.dbu.ugsmcs.authorization.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.authorization.dto.AuthorizationRuleResponse;
import et.edu.dbu.ugsmcs.authorization.entity.AuthorizationRule;
import et.edu.dbu.ugsmcs.authorization.repository.AuthorizationRuleRepository;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** Authorization rule service (FR-3.9). */
public class AuthorizationRuleService {

    private final AuthorizationRuleRepository repository;
    private final AuditService auditService;

    public AuthorizationRuleService(AuthorizationRuleRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    /** Every new category starts with "authorization not required". */
    @Transactional
    public AuthorizationRule createDefault(MaterialCategory category) {
        return repository.save(new AuthorizationRule(category, false, null));
    }

    @Transactional
    public AuthorizationRuleResponse setRequired(Long categoryId, boolean required, String actor) {
        AuthorizationRule rule = repository.findByCategoryId(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Authorization rule not found for category: " + categoryId));
        boolean old = rule.isAuthorizationRequired();
        rule.setAuthorizationRequired(required);
        rule.setUpdatedBy(actor);
        AuthorizationRule saved = repository.save(rule);
        auditService.record(actor, "AUTHORIZATION_RULE_CHANGED", "AuthorizationRule", saved.getId(),
                String.valueOf(old), String.valueOf(required), "Category: " + saved.getCategory().getName());
        return AuthorizationRuleResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public boolean isRequired(Long categoryId) {
        return repository.findByCategoryId(categoryId)
                .map(AuthorizationRule::isAuthorizationRequired)
                .orElse(false);
    }

    @Transactional(readOnly = true)
    public List<AuthorizationRuleResponse> findAll() {
        return repository.findAll().stream().map(AuthorizationRuleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public AuthorizationRuleResponse findByCategory(Long categoryId) {
        return repository.findByCategoryId(categoryId)
                .map(AuthorizationRuleResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Authorization rule not found for category: " + categoryId));
    }
}
