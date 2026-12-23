package et.edu.dbu.ugsmcs.downtime.service;

import et.edu.dbu.ugsmcs.audit.service.AuditService;
import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordInput;
import et.edu.dbu.ugsmcs.downtime.dto.DowntimeRecordResponse;
import et.edu.dbu.ugsmcs.downtime.entity.DowntimeApprovalStatus;
import et.edu.dbu.ugsmcs.downtime.entity.DowntimeRecord;
import et.edu.dbu.ugsmcs.downtime.entity.ReconciliationStatus;
import et.edu.dbu.ugsmcs.downtime.repository.DowntimeRecordRepository;
import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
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
class DowntimeReconciliationServiceTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-12-20T20:00:00Z");
    private static final String OFFICER = "officer1";
    private static final String ADMIN = "admin";

    @Mock DowntimeRecordRepository repository;
    @Mock MaterialRecordRepository materialRepository;
    @Mock MaterialTransactionRepository transactionRepository;
    @Mock AuditService auditService;

    DowntimeReconciliationService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        service = new DowntimeReconciliationService(repository, materialRepository,
                transactionRepository, auditService, clock);
        lenient().when(repository.save(any(DowntimeRecord.class)))
                .thenAnswer(inv -> {
                    DowntimeRecord r = inv.getArgument(0);
                    if (r.getId() == null) {
                        setField(r, "id", 100L);
                    }
                    return r;
                });
        lenient().when(transactionRepository.save(any(MaterialTransaction.class)))
                .thenAnswer(inv -> {
                    MaterialTransaction t = inv.getArgument(0);
                    if (t.getId() == null) {
                        setField(t, "id", 999L);
                    }
                    return t;
                });
        lenient().when(transactionRepository.findAll())
                .thenReturn(Collections.emptyList());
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

    private MaterialRecord material(CurrentStatus status) {
        MaterialCategory cat = new MaterialCategory("Laptops", "desc");
        setField(cat, "id", 1L);
        MaterialRecord m = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER,
                "Dell", "Latitude", cat, OwnershipType.PERSONALLY_OWNED, "tester");
        m.setSerialNumber("SN-001");
        m.setCurrentStatus(status);
        m.setApprovalStatus(ApprovalStatus.APPROVED);
        m.setLifecycleStatus(LifecycleStatus.ACTIVE);
        m.setActive(true);
        setField(m, "id", 1L);
        return m;
    }

    private DowntimeRecord record(DowntimeApprovalStatus approval, ReconciliationStatus reconciliation,
                                  MaterialRecord material, TransactionType type) {
        DowntimeRecord r = new DowntimeRecord("DWN-001", material, type,
                OFFICER, Instant.parse("2026-12-19T10:00:00Z"), null);
        r.setApprovalStatus(approval);
        r.setReconciliationStatus(reconciliation);
        setField(r, "id", 100L);
        return r;
    }

    private DowntimeRecordInput input(String ref, Long materialId, TransactionType type) {
        return new DowntimeRecordInput(ref, materialId, type,
                Instant.parse("2026-12-19T10:00:00Z"), null);
    }

    // ---- 1. submit saves a new record -------------------------------

    @Test
    void submit_saves_new_record_and_audits() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        when(repository.findByDowntimeReferenceNo("DWN-001")).thenReturn(Optional.empty());
        when(materialRepository.findById(1L)).thenReturn(Optional.of(m));

        DowntimeRecordResponse result = service.submit(
                input("DWN-001", 1L, TransactionType.ENTRY), OFFICER);

        assertThat(result.downtimeReferenceNo()).isEqualTo("DWN-001");
        assertThat(result.approvalStatus()).isEqualTo(DowntimeApprovalStatus.PENDING);
        assertThat(result.reconciliationStatus()).isEqualTo(ReconciliationStatus.PENDING);
        verify(auditService).record(eq(OFFICER), eq("DOWNTIME_RECORD_SUBMITTED"),
                eq("DowntimeRecord"), eq(100L), eq(null), eq("DWN-001"), any());
    }

    // ---- 2. submit with duplicate reference -> exception -------------

    @Test
    void submit_with_duplicate_reference_throws() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        DowntimeRecord existing = record(DowntimeApprovalStatus.PENDING,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findByDowntimeReferenceNo("DWN-001")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.submit(input("DWN-001", 1L, TransactionType.ENTRY), OFFICER))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("DWN-001");

        verify(repository, never()).save(any());
    }

    // ---- 3. submit with unknown material -> exception ----------------

    @Test
    void submit_with_unknown_material_throws() {
        when(repository.findByDowntimeReferenceNo("DWN-002")).thenReturn(Optional.empty());
        when(materialRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.submit(input("DWN-002", 999L, TransactionType.ENTRY), OFFICER))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(repository, never()).save(any());
    }

    // ---- 4. admin approves a pending record --------------------------

    @Test
    void admin_approves_pending_record() {
        DowntimeRecord r = record(DowntimeApprovalStatus.PENDING,
                ReconciliationStatus.PENDING, material(CurrentStatus.OUTSIDE), TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        DowntimeRecordResponse result = service.approve(100L, ADMIN, "Verified with paper register");

        assertThat(result.approvalStatus()).isEqualTo(DowntimeApprovalStatus.APPROVED);
        assertThat(result.approvedBy()).isEqualTo(ADMIN);
        assertThat(result.approvedAt()).isEqualTo(FIXED_NOW);
        verify(auditService).record(eq(ADMIN), eq("DOWNTIME_RECORD_APPROVED"),
                eq("DowntimeRecord"), eq(100L), eq("PENDING"), eq("APPROVED"), eq("Verified with paper register"));
    }

    // ---- 5. admin rejects a pending record ----------------------------

    @Test
    void admin_rejects_pending_record() {
        DowntimeRecord r = record(DowntimeApprovalStatus.PENDING,
                ReconciliationStatus.PENDING, material(CurrentStatus.OUTSIDE), TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        DowntimeRecordResponse result = service.rejectApproval(100L, ADMIN, "Not in paper register");

        assertThat(result.approvalStatus()).isEqualTo(DowntimeApprovalStatus.REJECTED);
        assertThat(result.reconciliationStatus()).isEqualTo(ReconciliationStatus.REJECTED);
        assertThat(result.approvedBy()).isEqualTo(ADMIN);
    }

    // ---- 6. reconcile entry on OUTSIDE material -> SUCCESS ----------

    @Test
    void reconcile_entry_on_outside_material_succeeds() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        DowntimeRecordResponse result = service.reconcile(100L, OFFICER, "Reconciled");

        assertThat(result.reconciliationStatus()).isEqualTo(ReconciliationStatus.RECONCILED);
        assertThat(result.reconciledBy()).isEqualTo(OFFICER);
        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        verify(materialRepository).save(m);
        verify(transactionRepository).save(any(MaterialTransaction.class));
    }

    // ---- 7. reconcile entry on already-INSIDE material -> blocked ---

    @Test
    void reconcile_entry_on_already_inside_material_throws() {
        MaterialRecord m = material(CurrentStatus.INSIDE);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.reconcile(100L, OFFICER, "Reconciled"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("INSIDE")
                .hasMessageContaining("OUTSIDE");

        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.INSIDE);
        verify(materialRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    // ---- 8. reconcile exit on INSIDE material -> SUCCESS ------------

    @Test
    void reconcile_exit_on_inside_material_succeeds() {
        MaterialRecord m = material(CurrentStatus.INSIDE);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.PENDING, m, TransactionType.EXIT);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        DowntimeRecordResponse result = service.reconcile(100L, OFFICER, "Reconciled");

        assertThat(result.reconciliationStatus()).isEqualTo(ReconciliationStatus.RECONCILED);
        assertThat(m.getCurrentStatus()).isEqualTo(CurrentStatus.OUTSIDE);
        verify(materialRepository).save(m);
        verify(transactionRepository).save(any(MaterialTransaction.class));
    }

    // ---- 9. reconcile on PENDING approval -> blocked ----------------

    @Test
    void reconcile_on_pending_approval_throws() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        DowntimeRecord r = record(DowntimeApprovalStatus.PENDING,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.reconcile(100L, OFFICER, "x"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("APPROVED");

        verify(materialRepository, never()).save(any());
        verify(transactionRepository, never()).save(any());
    }

    // ---- 10. reconcile on already-RECONCILED -> blocked ------------

    @Test
    void reconcile_on_already_reconciled_throws() {
        MaterialRecord m = material(CurrentStatus.INSIDE);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.RECONCILED, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.reconcile(100L, OFFICER, "x"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("reconciled");
    }

    // ---- 11. reconcile on inactive material -> blocked -------------

    @Test
    void reconcile_on_inactive_material_throws() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        m.setActive(false);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.reconcile(100L, OFFICER, "x"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("inactive");
    }

    // ---- 12. reconcile on non-ACTIVE lifecycle -> blocked ----------

    @Test
    void reconcile_on_lost_lifecycle_material_throws() {
        MaterialRecord m = material(CurrentStatus.OUTSIDE);
        m.setLifecycleStatus(LifecycleStatus.LOST);
        DowntimeRecord r = record(DowntimeApprovalStatus.APPROVED,
                ReconciliationStatus.PENDING, m, TransactionType.ENTRY);
        when(repository.findById(100L)).thenReturn(Optional.of(r));

        assertThatThrownBy(() -> service.reconcile(100L, OFFICER, "x"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ACTIVE");
    }
}
