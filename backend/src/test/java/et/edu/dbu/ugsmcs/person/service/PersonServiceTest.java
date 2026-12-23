package et.edu.dbu.ugsmcs.person.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.person.dto.PersonRequest;
import et.edu.dbu.ugsmcs.person.dto.PersonResponse;
import et.edu.dbu.ugsmcs.person.dto.PersonUpdateRequest;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.PersonVerification;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.PersonVerificationRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T12:00:00Z");
    private static final String ACTOR = "officer1";

    @Mock PersonRepository personRepo;
    @Mock PersonVerificationRepository verificationRepo;
    @Mock AuditService auditService;
    @Mock et.edu.dbu.ugsmcs.shared.service.FileStorageService fileStorage;

    PersonService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new PersonService(personRepo, verificationRepo, auditService, clock, fileStorage);

        lenient().when(personRepo.save(any(Person.class)))
                .thenAnswer(inv -> {
                    Person p = inv.getArgument(0);
                    if (p.getId() == null) {
                        setField(p, "id", 100L);
                    }
                    return p;
                });
    }

    // ---- helpers --------------------------------------------------------

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot set " + name, e);
        }
    }

    private Person existingStudent(Long id, boolean active) {
        Person p = new Person(PersonType.STUDENT, "Existing Student", "STU-OLD", null, "tester");
        p.setActive(active);
        setField(p, "id", id);
        return p;
    }

    private PersonRequest studentRequest(String idNumber) {
        return new PersonRequest(
                PersonType.STUDENT,          // 1 personType
                "Test Student",              // 2 fullName
                idNumber,                    // 3 identificationNumber
                null,                        // 4 identityDocumentType
                null,                        // 5 identityDocumentNumber
                "+251900000000",             // 6 phone
                true);                       // 7 identityVerified
    }

    private PersonRequest guestRequest(String docType, String docNumber) {
        return new PersonRequest(
                PersonType.GUEST,
                "Test Guest",
                null,
                docType,
                docNumber,
                "+251900000000",
                true);
    }

    // ---- 1. register student with valid data ---------------------------

    @Test
    void register_student_with_valid_data_succeeds() {
        when(personRepo.existsByPersonTypeAndIdentificationNumber(PersonType.STUDENT, "STU-001"))
                .thenReturn(false);

        PersonResponse result = service.register(studentRequest("STU-001"), ACTOR);

        assertThat(result.fullName()).isEqualTo("Test Student");
        assertThat(result.personType()).isEqualTo(PersonType.STUDENT);
        assertThat(result.identificationNumber()).isEqualTo("STU-001");
        verify(verificationRepo).save(any(PersonVerification.class));
    }

    // ---- 2. duplicate student ID ? throws ------------------------------

    @Test
    void register_duplicate_student_id_throws() {
        when(personRepo.existsByPersonTypeAndIdentificationNumber(PersonType.STUDENT, "STU-DUP"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.register(studentRequest("STU-DUP"), ACTOR))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("STU-DUP");

        verify(personRepo, never()).save(any());
    }

    // ---- 3. student without ID number ? throws -------------------------

    @Test
    void register_student_without_id_number_throws() {
        assertThatThrownBy(() -> service.register(studentRequest(null), ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("identification number");

        verify(personRepo, never()).save(any());
    }

    // ---- 4. staff without ID number ? throws ---------------------------

    @Test
    void register_staff_without_id_number_throws() {
        PersonRequest staff = new PersonRequest(
                PersonType.STAFF, "Test Staff", null,
                null, null, null, true);

        assertThatThrownBy(() -> service.register(staff, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("identification number");

        verify(personRepo, never()).save(any());
    }

    // ---- 5. guest without document ? throws ----------------------------

    @Test
    void register_guest_without_document_throws() {
        assertThatThrownBy(() -> service.register(guestRequest(null, null), ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("identity document");

        verify(personRepo, never()).save(any());
    }

    // ---- 6. guest gets a generated guestId -----------------------------

    @Test
    void register_guest_assigns_guest_id() {
        PersonResponse result = service.register(
                guestRequest("NATIONAL_ID", "1234567890"), ACTOR);

        assertThat(result.personType()).isEqualTo(PersonType.GUEST);
        // "G" + zero-padded id (100 in the mock save returns id=100)
        assertThat(result.guestId()).isEqualTo("G000100");
    }

    // ---- 7. identity not verified ? throws -----------------------------

    @Test
    void register_without_identity_verification_throws() {
        PersonRequest request = new PersonRequest(
                PersonType.STUDENT, "Test Student", "STU-UNVERIFIED",
                null, null, null, false);

        assertThatThrownBy(() -> service.register(request, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("verified");

        verify(personRepo, never()).save(any());
    }

    // ---- 8. update only non-restricted fields --------------------------

    @Test
    void update_only_changes_non_restricted_fields() {
        Person existing = existingStudent(100L, true);
        when(personRepo.findById(100L)).thenReturn(Optional.of(existing));

        PersonResponse result = service.update(100L,
                new PersonUpdateRequest("New Name", "+251911111111"), ACTOR);

        assertThat(result.fullName()).isEqualTo("New Name");
        assertThat(result.phone()).isEqualTo("+251911111111");
        // identification number unchanged ? restricted field
        assertThat(result.identificationNumber()).isEqualTo("STU-OLD");
        verify(auditService).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 9. deactivate sets active=false and audits --------------------

    @Test
    void deactivate_sets_active_false_and_audits() {
        Person existing = existingStudent(100L, true);
        when(personRepo.findById(100L)).thenReturn(Optional.of(existing));

        PersonResponse result = service.deactivate(100L, ACTOR);

        assertThat(result.active()).isFalse();
        assertThat(existing.isActive()).isFalse();
        verify(auditService).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 10. findById throws when not found ----------------------------

    @Test
    void findById_throws_when_not_found() {
        when(personRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
    }
}

