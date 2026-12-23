package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.authorization.service.AuthorizationRuleService;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.person.repository.PersonVerificationRepository;
import et.edu.dbu.ugsmcs.person.repository.ResponsibleEntityRepository;
import et.edu.dbu.ugsmcs.shared.exception.AuthorizationRequiredException;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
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
import java.time.ZoneOffset;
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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GateServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-20T12:00:00Z");
    private static final String ACTOR = "officer1";

    @Mock MaterialRecordRepository materialRepo;
    @Mock PersonRepository personRepo;
    @Mock ResponsibleEntityRepository entityRepo;
    @Mock MaterialTransactionRepository txRepo;
    @Mock AuthorizationVerificationRepository authVerifRepo;
    @Mock PersonVerificationRepository personVerifRepo;
    @Mock AuthorizationRuleService ruleService;

    GateService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new GateService(materialRepo, personRepo, entityRepo,
                txRepo, authVerifRepo, personVerifRepo, ruleService, clock);

        // Every test that reaches the SUCCESS path will save a transaction;
        // return the argument so the returned GateResult has an id.
        lenient().when(txRepo.save(any(MaterialTransaction.class)))
                .thenAnswer(inv -> {
                    MaterialTransaction tx = inv.getArgument(0);
                    setField(tx, "id", 999L);
                    return tx;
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

    private Person person(Long id) {
        Person p = new Person(PersonType.STUDENT, "Test Student", "STU-" + id, null, "tester");
        setField(p, "id", id);
        return p;
    }

    private ResponsibleEntity entity(Long id) {
        ResponsibleEntity e = new ResponsibleEntity("Department", "Academic");
        setField(e, "id", id);
        return e;
    }

    private MaterialCategory category(Long id) {
        MaterialCategory c = new MaterialCategory("Projectors", "desc");
        setField(c, "id", id);
        return c;
    }

    /** A material owned by a person, in the state where EXIT would succeed. */
    private MaterialRecord insidePersonOwned() {
        MaterialRecord m = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER, "Dell",
                "Latitude", category(1L), OwnershipType.PERSONALLY_OWNED, "tester");
        m.setOwnerPerson(person(10L));
        m.setCurrentStatus(CurrentStatus.INSIDE);
        m.setApprovalStatus(ApprovalStatus.APPROVED);
        m.setLifecycleStatus(LifecycleStatus.ACTIVE);
        m.setActive(true);
        setField(m, "id", 100L);
        return m;
    }

    private GateRequest exitPersonOwned(Boolean authVerified, String docNumber) {
        return new GateRequest(100L, 10L, null, null,
                true, true, authVerified, docNumber, null);
    }

    private GateRequest entryPersonOwned() {
        return new GateRequest(100L, 10L, null, null,
                true, true, null, null, null);
    }

    private GateRequest entityOwnedExit(Long carrierId, Boolean authVerified, String doc) {
        return new GateRequest(100L, null, 20L, carrierId,
                true, true, authVerified, doc, null);
    }

    // ---- 1. Successful entry -------------------------------------------

    @Test
    void successful_entry_sets_status_INSIDE_and_saves_SUCCESS_transaction() {
        MaterialRecord m = insidePersonOwned();
        m.setCurrentStatus(CurrentStatus.OUTSIDE);

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));

        GateResult result = service.process(entryPersonOwned(), TransactionType.ENTRY, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        verify(materialRepo).save(m);
        verify(txRepo).save(any(MaterialTransaction.class));
    }

    // ---- 2. Successful exit without authorization ----------------------

    @Test
    void successful_exit_sets_status_OUTSIDE_when_no_authorization_required() {
        MaterialRecord m = insidePersonOwned();

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));
        when(ruleService.isRequired(1L)).thenReturn(false);

        GateResult result = service.process(exitPersonOwned(null, null), TransactionType.EXIT, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);
        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.OUTSIDE);
        verify(materialRepo).save(m);
        verify(authVerifRepo, never()).save(any());
    }

    // ---- 3. Blocked exit ? no material save ----------------------------

    @Test
    void blocked_exit_saves_BLOCKED_transaction_and_does_not_change_status() {
        MaterialRecord m = insidePersonOwned();
        m.setCurrentStatus(CurrentStatus.OUTSIDE);  // exiting an OUTSIDE device -> ALREADY_OUTSIDE

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));

        GateResult result = service.process(exitPersonOwned(null, null), TransactionType.EXIT, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.BLOCKED);
        assertThat(result.blockReason()).isEqualTo(BlockReason.ALREADY_OUTSIDE);
        verify(materialRepo, never()).save(any());
        verify(txRepo).save(any(MaterialTransaction.class));
    }

    // ---- 4. Blocked entry ? no material save ---------------------------

    @Test
    void blocked_entry_saves_BLOCKED_transaction_and_does_not_change_status() {
        MaterialRecord m = insidePersonOwned();  // already INSIDE

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));

        GateResult result = service.process(entryPersonOwned(), TransactionType.ENTRY, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.BLOCKED);
        assertThat(result.blockReason()).isEqualTo(BlockReason.ALREADY_INSIDE);
        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        verify(materialRepo, never()).save(any());
        verify(txRepo).save(any(MaterialTransaction.class));
    }

    // ---- 5. Blocked with RECORD_NOT_FOUND ? identifier_checked must be false

    @Test
    void blocked_with_RECORD_NOT_FOUND_marks_identifierChecked_false() {
        // materialRepo returns null ? the record does not exist
        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.empty());

        GateResult result = service.process(entryPersonOwned(), TransactionType.ENTRY, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.BLOCKED);
        assertThat(result.blockReason()).isEqualTo(BlockReason.RECORD_NOT_FOUND);
        verify(materialRepo, never()).save(any());

        ArgumentCaptor<MaterialTransaction> captor = ArgumentCaptor.forClass(MaterialTransaction.class);
        verify(txRepo).save(captor.capture());
        assertThat(captor.getValue().isIdentifierChecked())
                .as("RECORD_NOT_FOUND: officer could not have checked an identifier")
                .isFalse();
    }

    // ---- 6. Exit with authorization required and verified --------------

    @Test
    void exit_with_authorization_required_and_verified_saves_AuthorizationVerification() {
        MaterialRecord m = insidePersonOwned();

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));
        when(ruleService.isRequired(1L)).thenReturn(true);

        GateResult result = service.process(
                exitPersonOwned(true, "AUTH-2026-001"), TransactionType.EXIT, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);
        verify(authVerifRepo).save(any(AuthorizationVerification.class));
    }

    // ---- 7. Exit with authorization required but NOT verified ----------

    @Test
    void exit_with_authorization_required_but_not_verified_throws_and_saves_nothing() {
        MaterialRecord m = insidePersonOwned();

        when(personRepo.findById(10L)).thenReturn(Optional.of(person(10L)));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));
        when(ruleService.isRequired(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.process(
                exitPersonOwned(false, null), TransactionType.EXIT, ACTOR))
                .isInstanceOf(AuthorizationRequiredException.class);

        verify(materialRepo, never()).save(any());
        verify(txRepo, never()).save(any());
        verify(authVerifRepo, never()).save(any());
    }

    // ---- 8. Entity-owned with carrier ? saves PersonVerification for carrier

    @Test
    void entity_owned_exit_with_carrier_saves_PersonVerification_for_carrier() {
        MaterialRecord m = insidePersonOwned();
        m.setOwnerPerson(null);
        m.setOwnerEntity(entity(20L));

        Person carrier = person(30L);
        when(entityRepo.findById(20L)).thenReturn(Optional.of(entity(20L)));
        when(personRepo.findById(30L)).thenReturn(Optional.of(carrier));
        when(materialRepo.findByIdForUpdate(100L)).thenReturn(Optional.of(m));
        when(ruleService.isRequired(1L)).thenReturn(false);

        GateResult result = service.process(
                entityOwnedExit(30L, null, null), TransactionType.EXIT, ACTOR);

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);
        verify(personVerifRepo).save(any());
    }

    // ---- 9. Identity not verified --------------------------------------

    @Test
    void identity_not_verified_throws_before_any_repository_call() {
        GateRequest request = new GateRequest(100L, 10L, null, null,
                false, true, null, null, null);

        assertThatThrownBy(() -> service.process(request, TransactionType.EXIT, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("identity");

        verifyNoInteractions(materialRepo, personRepo, entityRepo,
                txRepo, authVerifRepo, personVerifRepo, ruleService);
    }

    // ---- 10. Both person and entity given ------------------------------

    @Test
    void both_person_and_entity_given_throws() {
        GateRequest request = new GateRequest(100L, 10L, 20L, 30L,
                true, true, null, null, null);

        assertThatThrownBy(() -> service.process(request, TransactionType.EXIT, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Exactly one");
        verifyNoInteractions(materialRepo, personRepo, entityRepo);
    }

    // ---- 11. Neither person nor entity given ---------------------------

    @Test
    void neither_person_nor_entity_given_throws() {
        GateRequest request = new GateRequest(100L, null, null, null,
                true, true, null, null, null);

        assertThatThrownBy(() -> service.process(request, TransactionType.EXIT, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Exactly one");
        verifyNoInteractions(materialRepo, personRepo, entityRepo);
    }

    // ---- 12. Entity without carrier ------------------------------------

    @Test
    void entity_without_carrier_throws() {
        GateRequest request = new GateRequest(100L, null, 20L, null,
                true, true, null, null, null);

        assertThatThrownBy(() -> service.process(request, TransactionType.EXIT, ACTOR))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("carrier");
        verifyNoInteractions(materialRepo, personRepo, entityRepo);
    }
}

