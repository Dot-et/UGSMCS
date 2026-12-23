package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.transaction.dto.TransactionResponse;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransactionQueryServiceTest {

    @Mock MaterialTransactionRepository repository;

    TransactionQueryService service;

    @BeforeEach
    void setUp() {
        service = new TransactionQueryService(repository);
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

    private MaterialRecord materialRecord(Long id) {
        MaterialCategory cat = new MaterialCategory("Laptops", "desc");
        setField(cat, "id", 1L);
        MaterialRecord m = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER, "Dell",
                "Latitude", cat, OwnershipType.PERSONALLY_OWNED, "tester");
        m.setSerialNumber("SN-001");
        m.setCurrentStatus(CurrentStatus.INSIDE);
        setField(m, "id", id);
        return m;
    }

    private MaterialTransaction successTx(Long id, MaterialRecord material) {
        MaterialTransaction tx = MaterialTransaction.gate(material, 100L,
                TransactionType.EXIT, TransactionStatus.SUCCESS, null,
                null, null, null, "officer1",
                Instant.parse("2026-12-20T10:00:00Z"),
                true, true, "ok");
        setField(tx, "id", id);
        return tx;
    }

    private MaterialTransaction blockedTx(Long id, BlockReason reason) {
        MaterialTransaction tx = MaterialTransaction.gate(null, 999L,
                TransactionType.EXIT, TransactionStatus.BLOCKED, reason,
                null, null, null, "officer1",
                Instant.parse("2026-12-20T10:05:00Z"),
                false, false, null);
        setField(tx, "id", id);
        return tx;
    }

    // ---- 1. history with materialId delegates to findByMaterial --------

    @Test
    void history_with_materialId_calls_findByMaterial() {
        MaterialRecord m = materialRecord(100L);
        MaterialTransaction tx = successTx(1L, m);

        when(repository.findByMaterial(eq(100L), any(Pageable.class)))
                .thenReturn(List.of(tx));

        List<TransactionResponse> result = service.history(100L, 0, 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).type()).isEqualTo(TransactionType.EXIT);
        assertThat(result.get(0).status()).isEqualTo(TransactionStatus.SUCCESS);
        verify(repository).findByMaterial(eq(100L), any(Pageable.class));
    }

    // ---- 2. history without materialId delegates to findAll ------------

    @Test
    void history_without_materialId_calls_findAll() {
        MaterialRecord m = materialRecord(100L);
        MaterialTransaction tx = successTx(1L, m);
        Page<MaterialTransaction> page = new PageImpl<>(List.of(tx));

        when(repository.findAll(any(Pageable.class))).thenReturn(page);

        List<TransactionResponse> result = service.history(null, 0, 20);

        assertThat(result).hasSize(1);
        verify(repository).findAll(any(Pageable.class));
    }

    // ---- 3. history clamps the page size to safe bounds ----------------

    @Test
    void history_clamps_negative_page_and_huge_size() {
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.history(null, -5, 5000);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        Pageable used = captor.getValue();
        assertThat(used.getPageNumber()).isZero();
        assertThat(used.getPageSize()).isEqualTo(100);
    }

    // ---- 4. history clamps page size zero to one ----------------------

    @Test
    void history_clamps_zero_page_size_to_one() {
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.history(null, 0, 0);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(1);
    }

    // ---- 5. history without materialId sorts by transactionTime DESC ---

    @Test
    void history_without_materialId_sorts_by_transactionTime_desc() {
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        service.history(null, 0, 20);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        Sort sort = captor.getValue().getSort();
        assertThat(sort.getOrderFor("transactionTime")).isNotNull();
        assertThat(sort.getOrderFor("transactionTime").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    // ---- 6. blocked transaction is mapped with its blockReason --------

    @Test
    void history_maps_blocked_transaction_with_blockReason() {
        MaterialTransaction blocked = blockedTx(7L, BlockReason.RECORD_NOT_FOUND);
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(blocked)));

        List<TransactionResponse> result = service.history(null, 0, 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).status()).isEqualTo(TransactionStatus.BLOCKED);
        assertThat(result.get(0).blockReason()).isEqualTo(BlockReason.RECORD_NOT_FOUND);
        // FR-3.8.10: blocked rows keep their identifier-checked = false
        assertThat(result.get(0).identifierChecked()).isFalse();
    }

    // ---- 7. empty history returns empty list --------------------------

    @Test
    void history_returns_empty_list_when_no_transactions() {
        when(repository.findByMaterial(eq(100L), any(Pageable.class)))
                .thenReturn(List.of());

        List<TransactionResponse> result = service.history(100L, 0, 20);

        assertThat(result).isEmpty();
    }

    // ---- 8. history maps materialId even when material entity is null --

    @Test
    void historyByPerson_delegates_to_findByPersonIdOrCarrierId() {
        MaterialRecord m = materialRecord(100L);
        MaterialTransaction tx = successTx(1L, m);
        when(repository.findByPersonIdOrCarrierId(eq(28L), any(Pageable.class)))
                .thenReturn(java.util.List.of(tx));
        var result = service.historyByPerson(28L, 0, 20);
        assertThat(result).hasSize(1);
        verify(repository).findByPersonIdOrCarrierId(eq(28L), any(Pageable.class));
    }

    @Test
    void historyByPerson_clamps_page_and_size() {
        when(repository.findByPersonIdOrCarrierId(eq(28L), any(Pageable.class)))
                .thenReturn(java.util.List.of());
        service.historyByPerson(28L, -1, 9999);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findByPersonIdOrCarrierId(eq(28L), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    void history_uses_requestedMaterialId_when_material_entity_is_null() {
        // RECORD_NOT_FOUND: material entity is null, requestedMaterialId = 999
        MaterialTransaction blocked = blockedTx(7L, BlockReason.RECORD_NOT_FOUND);
        when(repository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(blocked)));

        List<TransactionResponse> result = service.history(null, 0, 20);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).materialId()).isEqualTo(999L);
        assertThat(result.get(0).material()).isNull();
    }
}

