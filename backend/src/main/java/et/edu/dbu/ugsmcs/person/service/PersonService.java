package et.edu.dbu.ugsmcs.person.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.person.dto.PersonRequest;
import et.edu.dbu.ugsmcs.person.dto.PersonResponse;
import et.edu.dbu.ugsmcs.person.dto.PersonUpdateRequest;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.PersonVerification;
import et.edu.dbu.ugsmcs.person.entity.VerificationContext;
import et.edu.dbu.ugsmcs.person.entity.VerificationMethod;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.PersonVerificationRepository;
import et.edu.dbu.ugsmcs.shared.service.FileStorageService;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.time.Clock;
import java.util.Optional;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PersonService {

    private final PersonRepository personRepository;
    private final PersonVerificationRepository verificationRepository;
    private final AuditService auditService;
    private final Clock clock;
    private final FileStorageService fileStorage;

    public PersonService(PersonRepository personRepository,
                         PersonVerificationRepository verificationRepository,
                         AuditService auditService,
                         Clock clock,
                         FileStorageService fileStorage) {
        this.personRepository = personRepository;
        this.verificationRepository = verificationRepository;
        this.auditService = auditService;
        this.clock = clock;
        this.fileStorage = fileStorage;
    }

    @Transactional
    public PersonResponse register(PersonRequest request, String actor) {
        if (!request.identityVerified()) {
            throw new BusinessRuleException("The identity must be verified (ID card or identity document) before registration");
        }
        String fullName = request.fullName().trim();
        Person person;
        VerificationMethod method;

        if (request.personType() == PersonType.GUEST) {
            String docType = blankToNull(request.identityDocumentType());
            String docNumber = blankToNull(request.identityDocumentNumber());
            if (docType == null || docNumber == null) {
                throw new BusinessRuleException("A guest needs an identity document type and number");
            }
            person = new Person(PersonType.GUEST, fullName, null, request.phone(), actor);
            person.setIdentityDocumentType(docType);
            person.setIdentityDocumentNumber(docNumber);
            method = VerificationMethod.GUEST_DOCUMENT;
        } else {
            String idNumber = blankToNull(request.identificationNumber());
            if (idNumber == null) {
                throw new BusinessRuleException("A student or staff member needs an identification number");
            }
            if (personRepository.existsByPersonTypeAndIdentificationNumber(request.personType(), idNumber)) {
                throw new DuplicateResourceException("A " + request.personType() + " with this identification number already exists: " + idNumber);
            }
            person = new Person(request.personType(), fullName, idNumber, request.phone(), actor);
            method = VerificationMethod.ID_CARD;
        }

        Person saved = personRepository.save(person);
        if (saved.getPersonType() == PersonType.GUEST) {
            saved.assignGuestId();
        }
        verificationRepository.save(new PersonVerification(saved, method, VerificationContext.REGISTRATION,
                actor, clock.instant(), null));
        auditService.record(actor, "PERSON_REGISTERED", "Person", saved.getId(), null, fullName,
                saved.getPersonType().name());
        return PersonResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<PersonResponse> search(String q) {
        String text = q == null ? "" : q.trim();
        return personRepository.search(text, PageRequest.of(0, 50)).stream().map(PersonResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public PersonResponse findById(Long id) {
        return PersonResponse.from(find(id));
    }

    /** Only non-restricted fields. Changing an identification number needs a Change Request (UC-11). */
    @Transactional
    public PersonResponse update(Long id, PersonUpdateRequest request, String actor) {
        Person person = find(id);
        String oldName = person.getFullName();
        person.setFullName(request.fullName().trim());
        person.setPhone(request.phone());
        Person saved = personRepository.save(person);
        auditService.record(actor, "PERSON_UPDATED", "Person", id, oldName, saved.getFullName(), null);
        return PersonResponse.from(saved);
    }

    @Transactional
    public PersonResponse deactivate(Long id, String actor) {
        Person person = find(id);
        person.setActive(false);
        Person saved = personRepository.save(person);
        auditService.record(actor, "PERSON_DEACTIVATED", "Person", id, "true", "false", null);
        return PersonResponse.from(saved);
    }

    /** Returns the photograph bytes for a person, if it exists. */
    @Transactional(readOnly = true)
    public Optional<byte[]> getPhotograph(Long id) {
        Person p = find(id);
        if (p.getPhotographReference() == null) return Optional.empty();
        byte[] bytes = fileStorage.readPersonPhoto(p.getPhotographReference());
        return bytes == null ? Optional.empty() : Optional.of(bytes);
    }

    @Transactional
    public void setPhotograph(Long id, String photographReference) {
        Person p = find(id);
        p.setPhotographReference(photographReference);
        personRepository.save(p);
    }

    private Person find(Long id) {
        return personRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Person not found: " + id));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

