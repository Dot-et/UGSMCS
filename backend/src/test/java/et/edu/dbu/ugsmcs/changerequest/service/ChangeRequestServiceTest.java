package et.edu.dbu.ugsmcs.changerequest.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestInput;
import et.edu.dbu.ugsmcs.changerequest.dto.ChangeRequestResponse;
import et.edu.dbu.ugsmcs.changerequest.entity.ChangeRequest;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestStatus;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestType;
import et.edu.dbu.ugsmcs.changerequest.repository.ChangeRequestRepository;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.repository.MaterialCategoryRepository;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChangeRequestServiceTest {

    private static final String OFFICER = "officer1";
    private static final String ADMIN = "admin";

    @Mock ChangeRequestRepository repository;
    @Mock PersonRepository personRepository;
    @Mock MaterialRecordRepository materialRepository;
    @Mock MaterialCategoryRepository categoryRepository;
    @Mock ResponsibleEntityRepository entityRepository;
    @Mock AuditService auditService;

    ChangeRequestService service;

    @BeforeEach
    void setUp() {
        service = new ChangeRequestService(repository, personRepository,
                materialRepository, categoryRepository, entityRepository, auditService);
        lenient().when(repository.save(any(ChangeRequest.class)))
                .thenAnswer(inv -> {
                    ChangeRequest r = inv.getArgument(0);
                    if (r.getId() == null) {
                        setField(r, "id", 100L);
                    }
                    return r;
                });
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot set " + name, e);
        }
    }

    private Person person(Long id, String idNumber) {
        Person p = new Person(et.edu.dbu.ugsmcs.person.entity.PersonType.STUDENT,
                "Test Student", idNumber, null, "tester");
        setField(p, "id", id);
        return p;
    }

    private MaterialCategory category(Long id, String name) {
        MaterialCategory c = new MaterialCategory(name, "desc");
        setField(c, "id", id);
        return c;
    }

    private MaterialRecord material(Long id, Person owner, MaterialCategory cat) {
        MaterialRecord m = new MaterialRecord(
                et.edu.dbu.ugsmcs.material.entity.EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude", cat, OwnershipType.PERSONALLY_OWNED, "tester");
        m.setOwnerPerson(owner);
        setField(m, "id", id);
        return m;
    }

    private ChangeRequest pendingRequest(String recordType, Long recordId,
                                         String fieldName, String proposedValue) {
        ChangeRequest r = new ChangeRequest(RequestType.RESTRICTED_FIELD_CHANGE,
                recordType, recordId, fieldName, proposedValue, "reason", OFFICER);
        setField(r, "id", 100L);
        return r;
    }

    private ChangeRequestInput input(String recordType, Long recordId,
                                     String fieldName, String proposedValue) {
        return new ChangeRequestInput(RequestType.RESTRICTED_FIELD_CHANGE,
                recordType, recordId, fieldName, proposedValue, "reason");
    }

    // ---- 1. submit saves a new PENDING request -----------------------

    @Test
    void submit_saves_new_PENDING_request_and_audits() {
        when(personRepository.existsById(1L)).thenReturn(true);

        ChangeRequestResponse result = service.submit(
                input("PERSON", 1L, "identificationNumber", "NEW-001"), OFFICER);

        assertThat(result.status()).isEqualTo(RequestStatus.PENDING);
        assertThat(result.requestedBy()).isEqualTo(OFFICER);
        assertThat(result.proposedValue()).isEqualTo("NEW-001");
        verify(auditService).record(eq(OFFICER), eq("CHANGE_REQUEST_SUBMITTED"),
                eq("ChangeRequest"), eq(100L), eq(null), eq("PENDING"), any());
    }

    // ---- 2. submit with unknown record type -> BusinessRuleException --

    @Test
    void submit_with_unknown_recordType_throws() {
        assertThatThrownBy(() -> service.submit(
                input("FOOBAR", 1L, "identificationNumber", "X"), OFFICER))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PERSON or MATERIAL");

        verify(repository, never()).save(any());
    }

    // ---- 3. submit for unknown PERSON -> ResourceNotFoundException ----

    @Test
    void submit_for_unknown_person_throws() {
        when(personRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> service.submit(
                input("PERSON", 999L, "identificationNumber", "X"), OFFICER))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).save(any());
    }

    // ---- 4. listPending returns only PENDING -------------------------

    @Test
    void listPending_returns_only_pending_requests() {
        when(repository.findByStatusOrderByRequestedAtDesc(RequestStatus.PENDING))
                .thenReturn(List.of(pendingRequest("PERSON", 1L, "identificationNumber", "X")));

        List<ChangeRequestResponse> result = service.listPending();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).status()).isEqualTo(RequestStatus.PENDING);
    }

    // ---- 5. listMine returns requests submitted by the actor ---------

    @Test
    void listMine_returns_only_own_requests() {
        when(repository.findByRequestedByOrderByRequestedAtDesc(OFFICER))
                .thenReturn(List.of(pendingRequest("PERSON", 1L, "identificationNumber", "X")));

        List<ChangeRequestResponse> result = service.listMine(OFFICER);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).requestedBy()).isEqualTo(OFFICER);
    }

    // ---- 6. approve changes Person identificationNumber --------------

    @Test
    void approve_person_identificationNumber_applies_change() {
        ChangeRequest req = pendingRequest("PERSON", 1L, "identificationNumber", "NEW-001");
        Person p = person(1L, "OLD-001");
        when(repository.findById(100L)).thenReturn(Optional.of(req));
        when(personRepository.findById(1L)).thenReturn(Optional.of(p));

        ChangeRequestResponse result = service.approve(100L, ADMIN, "Approved");

        assertThat(result.status()).isEqualTo(RequestStatus.APPROVED);
        assertThat(p.getIdentificationNumber()).isEqualTo("NEW-001");
        verify(personRepository).save(p);
        verify(auditService).record(eq(ADMIN), eq("CHANGE_REQUEST_APPROVED"),
                eq("ChangeRequest"), eq(100L), eq("PENDING"), eq("APPROVED"), any());
    }

    // ---- 7. approve changes Material ownershipType -------------------

    @Test
    void approve_material_ownershipType_applies_change() {
        ChangeRequest req = pendingRequest("MATERIAL", 5L, "ownershipType", "UNIVERSITY_OWNED");
        Person owner = person(1L, "STU-1");
        MaterialCategory cat = category(2L, "Laptops");
        MaterialRecord m = material(5L, owner, cat);
        when(repository.findById(100L)).thenReturn(Optional.of(req));
        when(materialRepository.findById(5L)).thenReturn(Optional.of(m));

        ChangeRequestResponse result = service.approve(100L, ADMIN, null);

        assertThat(result.status()).isEqualTo(RequestStatus.APPROVED);
        assertThat(m.getOwnershipType()).isEqualTo(OwnershipType.UNIVERSITY_OWNED);
        verify(materialRepository).save(m);
    }

    // ---- 8. approve changes Material ownerPerson ---------------------

    @Test
    void approve_material_ownerPerson_applies_change() {
        ChangeRequest req = pendingRequest("MATERIAL", 5L, "ownerPerson", "2");
        Person oldOwner = person(1L, "STU-1");
        Person newOwner = person(2L, "STU-2");
        MaterialCategory cat = category(2L, "Laptops");
        MaterialRecord m = material(5L, oldOwner, cat);
        when(repository.findById(100L)).thenReturn(Optional.of(req));
        when(materialRepository.findById(5L)).thenReturn(Optional.of(m));
        when(personRepository.findById(2L)).thenReturn(Optional.of(newOwner));

        service.approve(100L, ADMIN, null);

        assertThat(m.getOwnerPerson()).isSameAs(newOwner);
        assertThat(m.getOwnerEntity()).isNull();
    }

    // ---- 9. approve rejects non-PENDING request ----------------------

    @Test
    void approve_non_pending_request_throws() {
        ChangeRequest req = pendingRequest("PERSON", 1L, "identificationNumber", "X");
        req.setStatus(RequestStatus.APPROVED);
        when(repository.findById(100L)).thenReturn(Optional.of(req));

        assertThatThrownBy(() -> service.approve(100L, ADMIN, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PENDING");
    }

    // ---- 10. reject marks request REJECTED ---------------------------

    @Test
    void reject_marks_request_REJECTED_and_audits() {
        ChangeRequest req = pendingRequest("PERSON", 1L, "identificationNumber", "X");
        when(repository.findById(100L)).thenReturn(Optional.of(req));

        ChangeRequestResponse result = service.reject(100L, ADMIN, "Not justified");

        assertThat(result.status()).isEqualTo(RequestStatus.REJECTED);
        assertThat(result.decisionNote()).isEqualTo("Not justified");
        verify(auditService).record(eq(ADMIN), eq("CHANGE_REQUEST_REJECTED"),
                eq("ChangeRequest"), eq(100L), eq("PENDING"), eq("REJECTED"), eq("Not justified"));
    }
}
