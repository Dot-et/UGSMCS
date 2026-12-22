package et.edu.dbu.ugsmcs.changerequest.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestInput;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestResponse;
import et.edu.dbu.ugsmcs.changerequest.entity.ChangeRequest;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestStatus;
import et.edu.dbu.ugsmcs.changerequest.repository.ChangeRequestRepository;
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
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-3.12.8-3.12.12: Change Request workflow.
 *
 * A Security Officer submits a request to change a restricted field
 * (a Person's identification number, or a Material Record's ownership type,
 * owner, or category). The Administrator approves or rejects. The change is
 * applied only on approval.
 *
 * Restricted fields (FR-3.4.29, FR-3.2.24):
 *   PERSON   - identificationNumber
 *   MATERIAL - ownershipType, ownerPerson, ownerEntity, category
 */
@Service
public class ChangeRequestService {

    private final ChangeRequestRepository repository;
    private final PersonRepository personRepository;
    private final MaterialRecordRepository materialRepository;
    private final MaterialCategoryRepository categoryRepository;
    private final ResponsibleEntityRepository entityRepository;
    private final AuditService auditService;

    public ChangeRequestService(ChangeRequestRepository repository,
                                PersonRepository personRepository,
                                MaterialRecordRepository materialRepository,
                                MaterialCategoryRepository categoryRepository,
                                ResponsibleEntityRepository entityRepository,
                                AuditService auditService) {
        this.repository = repository;
        this.personRepository = personRepository;
        this.materialRepository = materialRepository;
        this.categoryRepository = categoryRepository;
        this.entityRepository = entityRepository;
        this.auditService = auditService;
    }

    @Transactional
    public ChangeRequestResponse submit(ChangeRequestInput input, String actor) {
        validateSubmit(input);

        ChangeRequest req = new ChangeRequest(
                input.requestType(), input.recordType(), input.recordId(),
                input.fieldName(), input.proposedValue(), input.reason(), actor);
        ChangeRequest saved = repository.save(req);

        auditService.record(actor, "CHANGE_REQUEST_SUBMITTED", "ChangeRequest",
                saved.getId(), null, saved.getStatus().name(),
                saved.getRecordType() + "/" + saved.getRecordId() + "." + saved.getFieldName());

        return ChangeRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ChangeRequestResponse> listPending() {
        return repository.findByStatusOrderByRequestedAtDesc(RequestStatus.PENDING)
                .stream().map(ChangeRequestResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<ChangeRequestResponse> listMine(String actor) {
        return repository.findByRequestedByOrderByRequestedAtDesc(actor)
                .stream().map(ChangeRequestResponse::from).toList();
    }

    @Transactional
    public ChangeRequestResponse approve(Long id, String admin, String note) {
        ChangeRequest req = getPending(id);

        applyChange(req);

        req.setStatus(RequestStatus.APPROVED);
        req.setDecidedBy(admin);
        req.setDecidedAt(Instant.now());
        req.setDecisionNote(note);
        ChangeRequest saved = repository.save(req);

        auditService.record(admin, "CHANGE_REQUEST_APPROVED", "ChangeRequest",
                saved.getId(), "PENDING", "APPROVED",
                saved.getRecordType() + "/" + saved.getRecordId() + "." + saved.getFieldName());

        return ChangeRequestResponse.from(saved);
    }

    @Transactional
    public ChangeRequestResponse reject(Long id, String admin, String note) {
        ChangeRequest req = getPending(id);
        req.setStatus(RequestStatus.REJECTED);
        req.setDecidedBy(admin);
        req.setDecidedAt(Instant.now());
        req.setDecisionNote(note);
        ChangeRequest saved = repository.save(req);

        auditService.record(admin, "CHANGE_REQUEST_REJECTED", "ChangeRequest",
                saved.getId(), "PENDING", "REJECTED", note);

        return ChangeRequestResponse.from(saved);
    }

    // ---- internal -------------------------------------------------------

    private ChangeRequest getPending(Long id) {
        ChangeRequest req = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Change request not found: " + id));
        if (req.getStatus() != RequestStatus.PENDING) {
            throw new BusinessRuleException(
                    "Only PENDING requests can be decided. Current status: " + req.getStatus());
        }
        return req;
    }

    private void validateSubmit(ChangeRequestInput input) {
        String recordType = input.recordType().trim().toUpperCase();
        if (!recordType.equals("PERSON") && !recordType.equals("MATERIAL")) {
            throw new BusinessRuleException(
                    "Record type must be PERSON or MATERIAL, got: " + input.recordType());
        }
        // Confirm the target record exists
        if (recordType.equals("PERSON")) {
            if (!personRepository.existsById(input.recordId())) {
                throw new ResourceNotFoundException("Person not found: " + input.recordId());
            }
        } else {
            if (!materialRepository.existsById(input.recordId())) {
                throw new ResourceNotFoundException("Material record not found: " + input.recordId());
            }
        }
    }

    private void applyChange(ChangeRequest req) {
        String recordType = req.getRecordType().trim().toUpperCase();
        switch (recordType) {
            case "PERSON" -> applyPersonChange(req);
            case "MATERIAL" -> applyMaterialChange(req);
            default -> throw new BusinessRuleException("Unknown record type: " + req.getRecordType());
        }
    }

    private void applyPersonChange(ChangeRequest req) {
        if (!req.getFieldName().equals("identificationNumber")) {
            throw new BusinessRuleException(
                    "Only 'identificationNumber' can be changed on a Person. Got: " + req.getFieldName());
        }
        Person person = personRepository.findById(req.getRecordId())
                .orElseThrow(() -> new ResourceNotFoundException("Person not found: " + req.getRecordId()));
        person.applyApprovedIdentificationChange(req.getProposedValue().trim());
        personRepository.save(person);
    }

    private void applyMaterialChange(ChangeRequest req) {
        MaterialRecord material = materialRepository.findById(req.getRecordId())
                .orElseThrow(() -> new ResourceNotFoundException("Material record not found: " + req.getRecordId()));

        switch (req.getFieldName()) {
            case "ownershipType" -> material.applyApprovedOwnershipTypeChange(
                    parseOwnershipType(req.getProposedValue()));
            case "ownerPerson" -> {
                Long personId = parseLong(req.getProposedValue(), "ownerPerson");
                Person p = personRepository.findById(personId)
                        .orElseThrow(() -> new ResourceNotFoundException("Person not found: " + personId));
                material.setOwnerPerson(p);
                material.setOwnerEntity(null);
            }
            case "ownerEntity" -> {
                Long entityId = parseLong(req.getProposedValue(), "ownerEntity");
                ResponsibleEntity e = entityRepository.findById(entityId)
                        .orElseThrow(() -> new ResourceNotFoundException("Responsible entity not found: " + entityId));
                material.setOwnerEntity(e);
                material.setOwnerPerson(null);
            }
            case "category" -> {
                Long categoryId = parseLong(req.getProposedValue(), "category");
                MaterialCategory c = categoryRepository.findById(categoryId)
                        .orElseThrow(() -> new ResourceNotFoundException("Category not found: " + categoryId));
                material.applyApprovedCategoryChange(c);
            }
            default -> throw new BusinessRuleException(
                    "Unsupported field for Material change: " + req.getFieldName());
        }
        materialRepository.save(material);
    }

    private OwnershipType parseOwnershipType(String value) {
        try {
            return OwnershipType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException("Invalid ownershipType: " + value);
        }
    }

    private Long parseLong(String value, String fieldName) {
        try {
            return Long.valueOf(value.trim());
        } catch (NumberFormatException e) {
            throw new BusinessRuleException(
                    "Field '" + fieldName + "' expects a numeric id, got: " + value);
        }
    }
}

