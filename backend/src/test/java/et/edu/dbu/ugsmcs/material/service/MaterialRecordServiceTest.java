package et.edu.dbu.ugsmcs.material.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.material.dto.MaterialRequest;
import et.edu.dbu.ugsmcs.material.dto.MaterialResponse;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.repository.MaterialCategoryRepository;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.service.OpeningEntryService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
class MaterialRecordServiceTest {

    private static final String ACTOR = "officer1";

    @Mock MaterialRecordRepository repository;
    @Mock MaterialCategoryRepository categoryRepository;
    @Mock PersonRepository personRepository;
    @Mock ResponsibleEntityRepository entityRepository;
    @Mock OpeningEntryService openingEntryService;
    @Mock AuditService auditService;

    MaterialRecordService service;

    @BeforeEach
    void setUp() {
        service = new MaterialRecordService(repository, categoryRepository,
                personRepository, entityRepository, openingEntryService, auditService);

        // every test that reaches save() returns the argument, with an id set
        lenient().when(repository.save(any(MaterialRecord.class)))
                .thenAnswer(inv -> {
                    MaterialRecord m = inv.getArgument(0);
                    if (m.getId() == null) {
                        setField(m, "id", 100L);
                    }
                    return m;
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

    private MaterialCategory category(Long id, boolean active) {
        MaterialCategory c = new MaterialCategory("Projectors", "desc");
        c.setActive(active);
        setField(c, "id", id);
        return c;
    }

    private Person person(Long id, boolean active) {
        Person p = new Person(PersonType.STUDENT, "Test Student", "STU-" + id, null, "tester");
        p.setActive(active);
        setField(p, "id", id);
        return p;
    }

    private ResponsibleEntity entity(Long id, boolean active) {
        ResponsibleEntity e = new ResponsibleEntity("Department", "Academic");
        e.setActive(active);
        setField(e, "id", id);
        return e;
    }

    /** A valid MaterialRequest with all fields the service requires. */
    private MaterialRequest request(OwnershipType ownership, Long personId, Long entityId,
                                    String serial, String tag, String alternative) {
        return new MaterialRequest(
                EquipmentType.LAPTOP_COMPUTER,   // 1 equipmentType
                "Dell",                          // 2 brand
                "Latitude",                      // 3 model
                serial,                          // 4 serialNumber
                tag,                             // 5 assetTag
                1L,                              // 6 categoryId
                ownership,                       // 7 ownershipType
                personId,                        // 8 personId
                entityId,                        // 9 entityId
                "test description",              // 10 description
                alternative,                     // 11 alternativeDescription
                CurrentStatus.OUTSIDE);          // 12 initialStatus
    }

    // ---- 1. personally owned with serial auto-approved -----------------

    @Test
    void register_personally_owned_with_serial_auto_approves() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(repository.existsBySerialNumber("SN-001")).thenReturn(false);
        when(repository.existsByAssetTag("AT-001")).thenReturn(false);
        when(personRepository.findById(10L)).thenReturn(Optional.of(person(10L, true)));

        MaterialResponse result = service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null, "SN-001", "AT-001", null),
                ACTOR);

        assertThat(result.approvalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        verify(auditService).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 2. university owned ? PENDING ---------------------------------

    @Test
    void register_university_owned_sets_approval_PENDING() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(repository.existsBySerialNumber("SN-002")).thenReturn(false);
        when(repository.existsByAssetTag("AT-002")).thenReturn(false);
        when(personRepository.findById(10L)).thenReturn(Optional.of(person(10L, true)));

        MaterialResponse result = service.register(
                request(OwnershipType.UNIVERSITY_OWNED, 10L, null, "SN-002", "AT-002", null),
                ACTOR);

        assertThat(result.approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
        verify(openingEntryService, never()).record(any(), any());
    }

    // ---- 3. no identifier + alternative ? PENDING ----------------------

    @Test
    void register_without_identifier_and_with_alternative_sets_PENDING() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(personRepository.findById(10L)).thenReturn(Optional.of(person(10L, true)));

        MaterialResponse result = service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        null, null, "Old laptop with cracked screen, no serial visible"),
                ACTOR);

        assertThat(result.approvalStatus()).isEqualTo(ApprovalStatus.PENDING);
    }

    // ---- 4. no identifier + no alternative ? throws --------------------

    @Test
    void register_without_identifier_and_without_alternative_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        null, null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("alternative");

        verify(repository, never()).save(any());
    }

    // ---- 5. duplicate serial ? throws ----------------------------------

    @Test
    void register_duplicate_serial_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(repository.existsBySerialNumber("SN-DUP")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        "SN-DUP", null, null),
                ACTOR))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Serial");

        verify(repository, never()).save(any());
    }

    // ---- 6. duplicate asset tag ? throws -------------------------------

    @Test
    void register_duplicate_asset_tag_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(repository.existsBySerialNumber("SN-006")).thenReturn(false);
        when(repository.existsByAssetTag("AT-DUP")).thenReturn(true);

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.UNIVERSITY_OWNED, 10L, null,
                        "SN-006", "AT-DUP", null),
                ACTOR))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("Asset");

        verify(repository, never()).save(any());
    }

    // ---- 7. unknown category ? throws ----------------------------------

    @Test
    void register_with_unknown_category_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        "SN-007", null, null),
                ACTOR))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).save(any());
    }

    // ---- 8. inactive category ? throws ---------------------------------

    @Test
    void register_with_inactive_category_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, false)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        "SN-008", null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inactive");

        verify(repository, never()).save(any());
    }

    // ---- 9. personally owned without person ? throws -------------------

    @Test
    void register_personally_owned_without_person_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, null, 20L,
                        "SN-009", null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("personally owned");

        verify(repository, never()).save(any());
    }

    // ---- 10. both person and entity ? throws ---------------------------

    @Test
    void register_with_both_owner_types_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.UNIVERSITY_OWNED, 10L, 20L,
                        "SN-010", null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Exactly one owner");

        verify(repository, never()).save(any());
    }

    // ---- 11. neither owner ? throws ------------------------------------

    @Test
    void register_with_neither_owner_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.UNIVERSITY_OWNED, null, null,
                        "SN-011", null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Exactly one owner");

        verify(repository, never()).save(any());
    }

    // ---- 12. inactive owner ? throws -----------------------------------

    @Test
    void register_with_inactive_person_throws() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, true)));
        when(repository.existsBySerialNumber("SN-012")).thenReturn(false);
        when(personRepository.findById(10L)).thenReturn(Optional.of(person(10L, false)));

        assertThatThrownBy(() -> service.register(
                request(OwnershipType.PERSONALLY_OWNED, 10L, null,
                        "SN-012", null, null),
                ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inactive");

        verify(repository, never()).save(any());
    }

    // ---- 13. approve PENDING INSIDE ? opening entry recorded -----------

    @Test
    void approve_pending_inside_records_opening_entry() {
        MaterialRecord pendingInside = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude", category(1L, true), OwnershipType.UNIVERSITY_OWNED, ACTOR);
        pendingInside.setCurrentStatus(CurrentStatus.INSIDE);
        pendingInside.setApprovalStatus(ApprovalStatus.PENDING);
        setField(pendingInside, "id", 100L);

        when(repository.findById(100L)).thenReturn(Optional.of(pendingInside));

        MaterialResponse result = service.approve(100L, ACTOR);

        assertThat(result.approvalStatus()).isEqualTo(ApprovalStatus.APPROVED);
        verify(openingEntryService).record(pendingInside, ACTOR);
        verify(auditService).record(any(), any(), any(), any(), any(), any(), any());
    }

    // ---- 14. approve non-PENDING ? throws ------------------------------

    @Test
    void approve_non_pending_throws() {
        MaterialRecord alreadyApproved = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude", category(1L, true), OwnershipType.UNIVERSITY_OWNED, ACTOR);
        alreadyApproved.setApprovalStatus(ApprovalStatus.APPROVED);
        setField(alreadyApproved, "id", 100L);

        when(repository.findById(100L)).thenReturn(Optional.of(alreadyApproved));

        assertThatThrownBy(() -> service.approve(100L, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("pending");

        verify(openingEntryService, never()).record(any(), any());
    }

    // ---- 15. deactivate sets active=false and audits -------------------

    @Test
    void deactivate_sets_active_false_and_audits() {
        MaterialRecord record = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude", category(1L, true), OwnershipType.PERSONALLY_OWNED, ACTOR);
        setField(record, "id", 100L);
        record.setActive(true);

        when(repository.findById(100L)).thenReturn(Optional.of(record));

        MaterialResponse result = service.deactivate(100L, ACTOR);

        assertThat(result.active()).isFalse();
        assertThat(record.isActive()).isFalse();
        verify(auditService).record(any(), any(), any(), any(), any(), any(), any());
    }
}

