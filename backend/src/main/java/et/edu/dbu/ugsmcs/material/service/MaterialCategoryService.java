package et.edu.dbu.ugsmcs.material.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.authorization.service.AuthorizationRuleService;
import et.edu.dbu.ugsmcs.material.dto.CategoryRequest;
import et.edu.dbu.ugsmcs.material.dto.CategoryResponse;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.repository.MaterialCategoryRepository;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** Material category service (FR-3.4.8). */
public class MaterialCategoryService {

    private final MaterialCategoryRepository repository;
    private final AuthorizationRuleService ruleService;
    private final AuditService auditService;

    public MaterialCategoryService(MaterialCategoryRepository repository,
                                   AuthorizationRuleService ruleService,
                                   AuditService auditService) {
        this.repository = repository;
        this.ruleService = ruleService;
        this.auditService = auditService;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request, String actor) {
        String name = request.name().trim();
        if (repository.existsByName(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }
        MaterialCategory category = new MaterialCategory(name, request.description());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        MaterialCategory saved = repository.save(category);
        ruleService.createDefault(saved);
        auditService.record(actor, "CATEGORY_CREATED", "MaterialCategory", saved.getId(), null, name, null);
        return CategoryResponse.from(saved);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, String actor) {
        MaterialCategory category = find(id);
        String oldName = category.getName();
        String name = request.name().trim();
        if (!name.equals(oldName) && repository.existsByName(name)) {
            throw new DuplicateResourceException("Category already exists: " + name);
        }
        category.setName(name);
        category.setDescription(request.description());
        if (request.active() != null) {
            category.setActive(request.active());
        }
        MaterialCategory saved = repository.save(category);
        auditService.record(actor, "CATEGORY_UPDATED", "MaterialCategory", id, oldName, name, null);
        return CategoryResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll() {
        return repository.findAll().stream().map(CategoryResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public CategoryResponse findById(Long id) {
        return CategoryResponse.from(find(id));
    }

    private MaterialCategory find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + id));
    }
}
