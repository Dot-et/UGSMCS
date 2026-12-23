package et.edu.dbu.ugsmcs.material.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.material.dto.MaterialRequest;
import et.edu.dbu.ugsmcs.material.dto.MaterialResponse;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.repository.MaterialCategoryRepository;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import et.edu.dbu.ugsmcs.transaction.service.OpeningEntryService;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** Material record lifecycle service (FR-3.4). */
public class MaterialRecordService {

    private final MaterialRecordRepository repository;
    private final MaterialCategoryRepository categoryRepository;
    private final PersonRepository personRepository;
    private final ResponsibleEntityRepository entityRepository;
    private final OpeningEntryService openingEntryService;
    private final AuditService auditService;

    public MaterialRecordService(MaterialRecordRepository repository,
                                 MaterialCategoryRepository categoryRepository,
                                 PersonRepository personRepository,
                                 ResponsibleEntityRepository entityRepository,
                                 OpeningEntryService openingEntryService,
                                 AuditService auditService) {
        this.repository = repository;
        this.categoryRepository = categoryRepository;
        this.personRepository = personRepository;
        this.entityRepository = entityRepository;
        this.openingEntryService = openingEntryService;
        this.auditService = auditService;
    }

    @Transactional
    public MaterialResponse register(MaterialRequest request, String actor) {
        MaterialCategory category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + request.categoryId()));
        if (!category.isActive()) {
            throw new BusinessRuleException("The category is inactive: " + category.getName());
        }

        boolean hasPerson = request.personId() != null;
        boolean hasEntity = request.entityId() != null;
        if (hasPerson == hasEntity) {
            throw new BusinessRuleException("Exactly one owner is required: a person or a responsible entity");
        }
        if (request.ownershipType() == OwnershipType.PERSONALLY_OWNED && !hasPerson) {
            throw new BusinessRuleException("A personally owned material must have a person as its owner");
        }

        String serial = blankToNull(request.serialNumber());
        String tag = blankToNull(request.assetTag());
        boolean noIdentifier = serial == null && tag == null;
        if (noIdentifier && blankToNull(request.alternativeDescription()) == null) {
            throw new BusinessRuleException("A material without a serial number or asset tag needs an alternative description");
        }
        if (serial != null && repository.existsBySerialNumber(serial)) {
            throw new DuplicateResourceException("Serial number already registered: " + serial);
        }
        if (tag != null && repository.existsByAssetTag(tag)) {
            throw new DuplicateResourceException("Asset tag already registered: " + tag);
        }

        MaterialRecord record = new MaterialRecord(request.equipmentType(), request.brand().trim(),
                request.model().trim(), category, request.ownershipType(), actor);
        record.setSerialNumber(serial);
        record.setAssetTag(tag);
        record.setDescription(request.description());
        record.setAlternativeDescription(blankToNull(request.alternativeDescription()));
        record.setCurrentStatus(request.initialStatus() == null ? CurrentStatus.OUTSIDE : request.initialStatus());

        if (hasPerson) {
            Person person = personRepository.findById(request.personId())
                    .orElseThrow(() -> new ResourceNotFoundException("Person not found: " + request.personId()));
            if (!person.isActive()) {
                throw new BusinessRuleException("The owner is inactive");
            }
            record.setOwnerPerson(person);
        } else {
            ResponsibleEntity entity = entityRepository.findById(request.entityId())
                    .orElseThrow(() -> new ResourceNotFoundException("Responsible entity not found: " + request.entityId()));
            if (!entity.isActive()) {
                throw new BusinessRuleException("The responsible entity is inactive");
            }
            record.setOwnerEntity(entity);
        }

        boolean needsApproval = request.ownershipType() == OwnershipType.UNIVERSITY_OWNED || noIdentifier;
        record.setApprovalStatus(needsApproval ? ApprovalStatus.PENDING : ApprovalStatus.APPROVED);

        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_REGISTERED", "MaterialRecord", saved.getId(), null,
                saved.getApprovalStatus().name(), saved.getBrand() + " " + saved.getModel());
        if (saved.getApprovalStatus() == ApprovalStatus.APPROVED && saved.getCurrentStatus() == CurrentStatus.INSIDE) {
            openingEntryService.record(saved, actor);
        }
        return MaterialResponse.from(saved);
    }

    @Transactional
    public MaterialResponse approve(Long id, String actor) {
        MaterialRecord record = find(id);
        requirePending(record);
        record.setApprovalStatus(ApprovalStatus.APPROVED);
        record.setApprovedBy(actor);
        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_APPROVED", "MaterialRecord", id, "PENDING", "APPROVED", null);
        if (saved.getCurrentStatus() == CurrentStatus.INSIDE) {
            openingEntryService.record(saved, actor);
        }
        return MaterialResponse.from(saved);
    }

    @Transactional
    public MaterialResponse reject(Long id, String actor) {
        MaterialRecord record = find(id);
        requirePending(record);
        record.setApprovalStatus(ApprovalStatus.REJECTED);
        record.setApprovedBy(actor);
        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_REJECTED", "MaterialRecord", id, "PENDING", "REJECTED", null);
        return MaterialResponse.from(saved);
    }

    @Transactional
    public MaterialResponse deactivate(Long id, String actor) {
        MaterialRecord record = find(id);
        record.setActive(false);
        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_DEACTIVATED", "MaterialRecord", id, "true", "false", null);
        return MaterialResponse.from(saved);
    }

    @Transactional
    public MaterialResponse changeLifecycle(Long id, LifecycleStatus status, String actor) {
        MaterialRecord record = find(id);
        LifecycleStatus old = record.getLifecycleStatus();
        record.setLifecycleStatus(status);
        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_LIFECYCLE_CHANGED", "MaterialRecord", id, old.name(), status.name(), null);
        return MaterialResponse.from(saved);
    }

    /** Administrator correction of INSIDE/OUTSIDE, always with a reason and an audit entry. */
    @Transactional
    public MaterialResponse correctStatus(Long id, CurrentStatus status, String reason, String actor) {
        MaterialRecord record = find(id);
        CurrentStatus old = record.getCurrentStatus();
        record.setCurrentStatus(status);
        MaterialRecord saved = repository.save(record);
        auditService.record(actor, "MATERIAL_STATUS_CORRECTED", "MaterialRecord", id, old.name(), status.name(), reason);
        return MaterialResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public MaterialResponse findById(Long id) {
        return MaterialResponse.from(find(id));
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> search(String q, ApprovalStatus approvalStatus) {
        PageRequest page = PageRequest.of(0, 100);
        List<MaterialRecord> found = approvalStatus != null
                ? repository.findByApprovalStatusOrderByIdDesc(approvalStatus, page)
                : repository.search(q == null ? "" : q.trim(), page);
        return found.stream().map(MaterialResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<MaterialResponse> findByPerson(Long personId) {
        return repository.findByOwnerPersonIdOrderByIdDesc(personId)
                .stream().map(MaterialResponse::from).toList();
    }

    private MaterialRecord find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Material record not found: " + id));
    }

    private static void requirePending(MaterialRecord record) {
        if (record.getApprovalStatus() != ApprovalStatus.PENDING) {
            throw new BusinessRuleException("Only pending records can be approved or rejected");
        }
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

