package et.edu.dbu.ugsmcs.person.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.person.dto.EntityRequest;
import et.edu.dbu.ugsmcs.person.dto.EntityResponse;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResponsibleEntityService {

    private final ResponsibleEntityRepository repository;
    private final AuditService auditService;

    public ResponsibleEntityService(ResponsibleEntityRepository repository, AuditService auditService) {
        this.repository = repository;
        this.auditService = auditService;
    }

    @Transactional
    public EntityResponse create(EntityRequest request, String actor) {
        String name = request.name().trim();
        if (repository.existsByName(name)) {
            throw new DuplicateResourceException("Responsible entity already exists: " + name);
        }
        ResponsibleEntity saved = repository.save(new ResponsibleEntity(name, request.description()));
        auditService.record(actor, "ENTITY_CREATED", "ResponsibleEntity", saved.getId(), null, name, null);
        return EntityResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<EntityResponse> findAll() {
        return repository.findAll().stream().map(EntityResponse::from).toList();
    }
}