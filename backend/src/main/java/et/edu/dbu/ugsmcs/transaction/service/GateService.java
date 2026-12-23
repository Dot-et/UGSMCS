package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.authorization.service.AuthorizationRuleService;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.PersonVerification;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.person.entity.VerificationContext;
import et.edu.dbu.ugsmcs.person.entity.VerificationMethod;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.PersonVerificationRepository;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.AuthorizationRequiredException;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import et.edu.dbu.ugsmcs.transaction.dto.GateRequest;
import et.edu.dbu.ugsmcs.transaction.dto.GateResult;
import et.edu.dbu.ugsmcs.transaction.entity.AuthorizationVerification;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.repository.AuthorizationVerificationRepository;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** UC-05 (entry) and UC-06 (exit), including Block Status and the exit authorization check. */
@Service
/** Gate entry/exit transaction service (FR-3.5?3.6). */
public class GateService {

    private final MaterialRecordRepository materialRepository;
    private final PersonRepository personRepository;
    private final ResponsibleEntityRepository entityRepository;
    private final MaterialTransactionRepository transactionRepository;
    private final AuthorizationVerificationRepository authorizationVerificationRepository;
    private final PersonVerificationRepository personVerificationRepository;
    private final AuthorizationRuleService ruleService;
    private final Clock clock;

    public GateService(MaterialRecordRepository materialRepository,
                       PersonRepository personRepository,
                       ResponsibleEntityRepository entityRepository,
                       MaterialTransactionRepository transactionRepository,
                       AuthorizationVerificationRepository authorizationVerificationRepository,
                       PersonVerificationRepository personVerificationRepository,
                       AuthorizationRuleService ruleService,
                       Clock clock) {
        this.materialRepository = materialRepository;
        this.personRepository = personRepository;
        this.entityRepository = entityRepository;
        this.transactionRepository = transactionRepository;
        this.authorizationVerificationRepository = authorizationVerificationRepository;
        this.personVerificationRepository = personVerificationRepository;
        this.ruleService = ruleService;
        this.clock = clock;
    }

    /**
     * Success changes the material status and saves the history. A block saves a BLOCKED row and
     * changes nothing else. A missing paper authorization throws, and nothing is saved at all.
     */
    @Transactional
    public GateResult process(GateRequest request, TransactionType type, String actor) {
        if (!request.identityVerified()) {
            throw new BusinessRuleException("The identity of the person must be verified before a gate transaction");
        }
        boolean hasPerson = request.personId() != null;
        boolean hasEntity = request.entityId() != null;
        if (hasPerson == hasEntity) {
            throw new BusinessRuleException("Exactly one of person or responsible entity is required");
        }
        if (hasEntity && request.carrierPersonId() == null) {
            throw new BusinessRuleException("A carrier person is required when the material belongs to a responsible entity");
        }

        Person person = hasPerson ? findPerson(request.personId()) : null;
        ResponsibleEntity entity = hasEntity ? findEntity(request.entityId()) : null;
        Person carrier = request.carrierPersonId() == null ? null : findPerson(request.carrierPersonId());
        Person presenter = hasPerson ? person : carrier;

        // row lock: two officers cannot move the same device at the same time
        MaterialRecord material = materialRepository.findByIdForUpdate(request.materialId()).orElse(null);
        Instant now = clock.instant();

        Optional<BlockReason> block = GateRules.firstBlockReason(material, type, request.personId(),
                request.entityId(), request.identifierConfirmed());
        if (block.isPresent()) {
            MaterialTransaction blocked = transactionRepository.save(MaterialTransaction.gate(material,
                    request.materialId(), type, TransactionStatus.BLOCKED, block.get(), person, entity, carrier,
                    actor, now, material != null, request.identifierConfirmed(), request.notes()));
            return new GateResult(TransactionStatus.BLOCKED, block.get(), block.get().getMessage(),
                    blocked.getId(), material == null ? null : material.getCurrentStatus());
        }

        boolean authorizationRequired = type == TransactionType.EXIT
                && ruleService.isRequired(material.getCategory().getId());
        String documentNumber = blankToNull(request.authorizationDocumentNumber());
        if (authorizationRequired
                && (!Boolean.TRUE.equals(request.authorizationVerified()) || documentNumber == null)) {
            throw new AuthorizationRequiredException(
                    "A verified paper authorization is required to take this material out. The exit is not approved.");
        }

        material.setCurrentStatus(type == TransactionType.EXIT ? CurrentStatus.OUTSIDE : CurrentStatus.INSIDE);
        materialRepository.save(material);

        MaterialTransaction success = transactionRepository.save(MaterialTransaction.gate(material,
                request.materialId(), type, TransactionStatus.SUCCESS, null, person, entity, carrier, actor, now,
                true, true, request.notes()));

        if (authorizationRequired) {
            authorizationVerificationRepository.save(new AuthorizationVerification(success, documentNumber,
                    actor, now, request.notes()));
        }
        if (presenter != null) {
            personVerificationRepository.save(new PersonVerification(presenter, methodFor(presenter),
                    VerificationContext.TRANSACTION, actor, now, success.getId()));
        }
        String message = type == TransactionType.EXIT ? "Exit recorded" : "Entry recorded";
        return new GateResult(TransactionStatus.SUCCESS, null, message, success.getId(), material.getCurrentStatus());
    }

    private Person findPerson(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Person not found: " + id));
    }

    private ResponsibleEntity findEntity(Long id) {
        return entityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Responsible entity not found: " + id));
    }

    private static VerificationMethod methodFor(Person person) {
        return person.getPersonType() == PersonType.GUEST
                ? VerificationMethod.GUEST_DOCUMENT : VerificationMethod.ID_CARD;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

