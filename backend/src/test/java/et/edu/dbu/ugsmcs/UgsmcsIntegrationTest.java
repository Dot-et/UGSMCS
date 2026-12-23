package et.edu.dbu.ugsmcs;

import et.edu.dbu.ugsmcs.authorization.entity.AuthorizationRule;
import et.edu.dbu.ugsmcs.authorization.repository.AuthorizationRuleRepository;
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
import et.edu.dbu.ugsmcs.person.repository.PersonRepository;
import et.edu.dbu.ugsmcs.shared.exception.AuthorizationRequiredException;
import et.edu.dbu.ugsmcs.transaction.dto.GateRequest;
import et.edu.dbu.ugsmcs.transaction.dto.GateResult;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.repository.AuthorizationVerificationRepository;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import et.edu.dbu.ugsmcs.transaction.service.GateService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end integration tests ? real Spring context, real PostgreSQL.
 *
 * @Transactional on the class makes each test run inside one transaction that
 * rolls back at the end. No test data persists in the database after the test.
 *
 * These tests exercise the full flow: repositories save real rows, GateService
 * runs real queries with row locking, transaction history rows are created,
 * status changes persist. None of this can be tested with mocks.
 */
@SpringBootTest
@Transactional
class UgsmcsIntegrationTest {

    @Autowired MaterialCategoryRepository categoryRepo;
    @Autowired AuthorizationRuleRepository ruleRepo;
    @Autowired PersonRepository personRepo;
    @Autowired MaterialRecordRepository materialRepo;
    @Autowired MaterialTransactionRepository txRepo;
    @Autowired AuthorizationVerificationRepository authVerifRepo;
    @Autowired GateService gateService;

    // ---- setup helpers -------------------------------------------------

    private MaterialCategory createCategory(String name) {
        return categoryRepo.save(new MaterialCategory(name, "Integration test category"));
    }

    private Person createStudent(String idNumber) {
        Person p = new Person(PersonType.STUDENT, "Integration Test Student",
                idNumber, "+251900000000", "integration-test");
        return personRepo.save(p);
    }

    private MaterialRecord createPersonallyOwnedMaterial(Person owner,
                                                         MaterialCategory category,
                                                         String serial) {
        MaterialRecord m = new MaterialRecord(
                EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude",
                category,
                OwnershipType.PERSONALLY_OWNED,
                "integration-test");
        m.setSerialNumber(serial);
        m.setOwnerPerson(owner);
        m.setCurrentStatus(CurrentStatus.OUTSIDE);
        m.setApprovalStatus(ApprovalStatus.APPROVED);
        m.setLifecycleStatus(LifecycleStatus.ACTIVE);
        m.setActive(true);
        return materialRepo.save(m);
    }

    private GateRequest entryRequest(Long materialId, Long personId) {
        return new GateRequest(materialId, personId, null, null,
                true, true, null, null, null);
    }

    private GateRequest exitRequest(Long materialId, Long personId,
                                    boolean authorizationVerified, String documentNumber) {
        return new GateRequest(materialId, personId, null, null,
                true, true, authorizationVerified, documentNumber, null);
    }

    // ---- 1. entry flow updates status and writes transaction history ---

    @Test
    void entry_flow_updates_status_and_history() {
        Person student = createStudent("STU-INT-" + UUID.randomUUID());
        MaterialCategory category = createCategory("Cat-" + UUID.randomUUID());
        // createDefault creates a rule with required = false
        ruleRepo.save(new AuthorizationRule(category, false, null));
        MaterialRecord material = createPersonallyOwnedMaterial(student, category,
                "SN-INT-" + UUID.randomUUID());

        assertThat(material.getCurrentStatus()).isEqualTo(CurrentStatus.OUTSIDE);
        assertThat(material.getAvailableQuantity()).isZero();

        GateResult result = gateService.process(entryRequest(material.getId(), student.getId()),
                TransactionType.ENTRY, "officer1");

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);

        // reload from database ? confirm the change persisted
        MaterialRecord reloaded = materialRepo.findById(material.getId()).orElseThrow();
        assertThat(reloaded.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        assertThat(reloaded.getAvailableQuantity()).isEqualTo(1);

        // confirm the SUCCESS transaction was written
        List<MaterialTransaction> txs = txRepo.findAll();
        MaterialTransaction successTx = txs.stream()
                .filter(t -> t.getMaterial() != null && t.getMaterial().getId().equals(material.getId()))
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .findFirst()
                .orElseThrow();
        assertThat(successTx.getType()).isEqualTo(TransactionType.ENTRY);
        assertThat(successTx.getPerformedBy()).isEqualTo("officer1");
    }

    // ---- 2. exit with authorization required ? blocked then allowed ----

    @Test
    void exit_flow_with_authorization_required_records_verification() {
        Person student = createStudent("STU-INT-" + UUID.randomUUID());
        MaterialCategory category = createCategory("Cat-" + UUID.randomUUID());
        ruleRepo.save(new AuthorizationRule(category, true, "admin")); // required = true
        MaterialRecord material = createPersonallyOwnedMaterial(student, category,
                "SN-INT-" + UUID.randomUUID());

        // first bring it INSIDE
        gateService.process(entryRequest(material.getId(), student.getId()),
                TransactionType.ENTRY, "officer1");

        // exit WITHOUT authorization ? expect AuthorizationRequiredException
        assertThatThrownBy(() -> gateService.process(
                exitRequest(material.getId(), student.getId(), false, null),
                TransactionType.EXIT, "officer1"))
                .isInstanceOf(AuthorizationRequiredException.class);

        // the material must still be INSIDE (no partial state)
        MaterialRecord afterBlocked = materialRepo.findById(material.getId()).orElseThrow();
        assertThat(afterBlocked.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);

        // exit WITH authorization ? expect SUCCESS
        GateResult result = gateService.process(
                exitRequest(material.getId(), student.getId(), true, "AUTH-2026-001"),
                TransactionType.EXIT, "officer1");

        assertThat(result.status()).isEqualTo(TransactionStatus.SUCCESS);

        MaterialRecord afterSuccess = materialRepo.findById(material.getId()).orElseThrow();
        assertThat(afterSuccess.getCurrentStatus()).isEqualTo(CurrentStatus.OUTSIDE);

        // verify the AuthorizationVerification row was created
        assertThat(authVerifRepo.findAll()).isNotEmpty();
        assertThat(authVerifRepo.findAll())
                .anyMatch(v -> "AUTH-2026-001".equals(v.getDocumentNumber()));
    }

    // ---- 3. blocked entry does not change status -----------------------

    @Test
    void blocked_entry_does_not_change_status() {
        Person student = createStudent("STU-INT-" + UUID.randomUUID());
        MaterialCategory category = createCategory("Cat-" + UUID.randomUUID());
        ruleRepo.save(new AuthorizationRule(category, false, null));
        MaterialRecord material = createPersonallyOwnedMaterial(student, category,
                "SN-INT-" + UUID.randomUUID());

        // first entry ? material goes INSIDE
        gateService.process(entryRequest(material.getId(), student.getId()),
                TransactionType.ENTRY, "officer1");

        // second entry on the same material ? must be BLOCKED with ALREADY_INSIDE
        GateResult result = gateService.process(
                entryRequest(material.getId(), student.getId()),
                TransactionType.ENTRY, "officer1");

        assertThat(result.status()).isEqualTo(TransactionStatus.BLOCKED);
        assertThat(result.blockReason()).isEqualTo(BlockReason.ALREADY_INSIDE);

        // status must remain INSIDE
        MaterialRecord afterBlocked = materialRepo.findById(material.getId()).orElseThrow();
        assertThat(afterBlocked.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        assertThat(afterBlocked.getAvailableQuantity()).isEqualTo(1);

        // there must be exactly one SUCCESS transaction for this material
        long successCount = txRepo.findAll().stream()
                .filter(t -> t.getMaterial() != null && t.getMaterial().getId().equals(material.getId()))
                .filter(t -> t.getStatus() == TransactionStatus.SUCCESS)
                .count();
        assertThat(successCount).isEqualTo(1);

        // and at least one BLOCKED transaction with ALREADY_INSIDE
        long blockedCount = txRepo.findAll().stream()
                .filter(t -> t.getMaterial() != null && t.getMaterial().getId().equals(material.getId()))
                .filter(t -> t.getStatus() == TransactionStatus.BLOCKED)
                .filter(t -> t.getBlockReason() == BlockReason.ALREADY_INSIDE)
                .count();
        assertThat(blockedCount).isEqualTo(1);
    }
}
