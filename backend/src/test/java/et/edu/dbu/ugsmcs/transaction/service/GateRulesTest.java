package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.material.entity.ApprovalStatus;
import et.edu.dbu.ugsmcs.material.entity.CurrentStatus;
import et.edu.dbu.ugsmcs.material.entity.EquipmentType;
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.entity.OwnershipType;
import et.edu.dbu.ugsmcs.person.entity.Person;
import et.edu.dbu.ugsmcs.person.entity.PersonType;
import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;
import et.edu.dbu.ugsmcs.transaction.entity.BlockReason;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import java.util.Optional;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GateRulesTest {

    private Person person(Long id) {
        Person p = new Person(PersonType.STUDENT, "Test Student", "STU-001", null, "tester");
        setField(p, "id", id);
        return p;
    }

    private ResponsibleEntity entity(Long id) {
        ResponsibleEntity e = new ResponsibleEntity("Department", "Academic");
        setField(e, "id", id);
        return e;
    }

    private MaterialCategory category() {
        MaterialCategory c = new MaterialCategory("Projectors", "Projector category");
        setField(c, "id", 1L);
        return c;
    }

    private MaterialRecord validInsideMaterial() {
        MaterialRecord m = new MaterialRecord(EquipmentType.LAPTOP_COMPUTER, "Dell",
                "Latitude", category(), OwnershipType.PERSONALLY_OWNED, "tester");
        m.setOwnerPerson(person(1L));
        m.setCurrentStatus(CurrentStatus.INSIDE);
        m.setApprovalStatus(ApprovalStatus.APPROVED);
        m.setLifecycleStatus(LifecycleStatus.ACTIVE);
        m.setActive(true);
        setField(m, "id", 100L);
        return m;
    }

    private static void setField(Object target, String name, Object value) {
        try {
            var f = target.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot set " + name + " on " + target, e);
        }
    }

    @Test
    void returns_RECORD_NOT_FOUND_when_material_is_null() {
        assertThat(GateRules.firstBlockReason(null, TransactionType.ENTRY, 1L, null, true))
                .contains(BlockReason.RECORD_NOT_FOUND);
    }

    @Test
    void returns_RECORD_INACTIVE_when_record_is_not_active() {
        MaterialRecord m = validInsideMaterial();
        m.setActive(false);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.RECORD_INACTIVE);
    }

    @Test
    void returns_NOT_APPROVED_when_pending() {
        MaterialRecord m = validInsideMaterial();
        m.setApprovalStatus(ApprovalStatus.PENDING);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.NOT_APPROVED);
    }

    @Test
    void returns_NOT_APPROVED_when_rejected() {
        MaterialRecord m = validInsideMaterial();
        m.setApprovalStatus(ApprovalStatus.REJECTED);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.NOT_APPROVED);
    }

    @Test
    void returns_LIFECYCLE_RESTRICTED_when_LOST() {
        MaterialRecord m = validInsideMaterial();
        m.setLifecycleStatus(LifecycleStatus.LOST);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.LIFECYCLE_RESTRICTED);
    }

    @Test
    void returns_LIFECYCLE_RESTRICTED_when_STOLEN() {
        MaterialRecord m = validInsideMaterial();
        m.setLifecycleStatus(LifecycleStatus.STOLEN);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.LIFECYCLE_RESTRICTED);
    }

    @Test
    void returns_LIFECYCLE_RESTRICTED_when_TRANSFERRED() {
        MaterialRecord m = validInsideMaterial();
        m.setLifecycleStatus(LifecycleStatus.TRANSFERRED);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.LIFECYCLE_RESTRICTED);
    }

    @Test
    void returns_IDENTIFIER_MISMATCH_when_not_confirmed() {
        MaterialRecord m = validInsideMaterial();
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, false))
                .contains(BlockReason.IDENTIFIER_MISMATCH);
    }

    @Test
    void returns_OWNER_MISMATCH_when_person_owner_differs() {
        MaterialRecord m = validInsideMaterial();
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 999L, null, true))
                .contains(BlockReason.OWNER_MISMATCH);
    }

    @Test
    void returns_OWNER_MISMATCH_when_entity_owner_differs() {
        MaterialRecord m = validInsideMaterial();
        m.setOwnerPerson(null);
        m.setOwnerEntity(entity(50L));
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, null, 999L, true))
                .contains(BlockReason.OWNER_MISMATCH);
    }

    @Test
    void returns_OWNER_MISMATCH_when_entity_expected_but_person_given() {
        MaterialRecord m = validInsideMaterial();
        m.setOwnerPerson(null);
        m.setOwnerEntity(entity(50L));
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.OWNER_MISMATCH);
    }

    @Test
    void returns_ALREADY_INSIDE_when_entry_targets_inside_material() {
        MaterialRecord m = validInsideMaterial();
        assertThat(GateRules.firstBlockReason(m, TransactionType.ENTRY, 1L, null, true))
                .contains(BlockReason.ALREADY_INSIDE);
    }

    @Test
    void returns_ALREADY_OUTSIDE_when_exit_targets_outside_material() {
        MaterialRecord m = validInsideMaterial();
        m.setCurrentStatus(CurrentStatus.OUTSIDE);
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .contains(BlockReason.ALREADY_OUTSIDE);
    }

    @Test
    void returns_empty_for_valid_ENTRY_on_outside_material() {
        MaterialRecord m = validInsideMaterial();
        m.setCurrentStatus(CurrentStatus.OUTSIDE);
        assertThat(GateRules.firstBlockReason(m, TransactionType.ENTRY, 1L, null, true))
                .isEmpty();
    }

    @Test
    void returns_empty_for_valid_EXIT_on_inside_material() {
        MaterialRecord m = validInsideMaterial();
        assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 1L, null, true))
                .isEmpty();
    }

    @Nested
    class PrimaryReasonOrder {

        @Test
        void inactive_beats_not_approved_and_lifecycle_and_owner_and_direction() {
            MaterialRecord m = validInsideMaterial();
            m.setActive(false);
            m.setApprovalStatus(ApprovalStatus.PENDING);
            m.setLifecycleStatus(LifecycleStatus.LOST);
            assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 999L, null, false))
                    .contains(BlockReason.RECORD_INACTIVE);
        }

        @Test
        void not_approved_beats_lifecycle_and_owner_and_direction() {
            MaterialRecord m = validInsideMaterial();
            m.setApprovalStatus(ApprovalStatus.PENDING);
            m.setLifecycleStatus(LifecycleStatus.LOST);
            assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 999L, null, false))
                    .contains(BlockReason.NOT_APPROVED);
        }

        @Test
        void lifecycle_beats_identifier_and_owner() {
            MaterialRecord m = validInsideMaterial();
            m.setLifecycleStatus(LifecycleStatus.STOLEN);
            assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 999L, null, false))
                    .contains(BlockReason.LIFECYCLE_RESTRICTED);
        }

        @Test
        void identifier_beats_owner_and_direction() {
            MaterialRecord m = validInsideMaterial();
            assertThat(GateRules.firstBlockReason(m, TransactionType.EXIT, 999L, null, false))
                    .contains(BlockReason.IDENTIFIER_MISMATCH);
        }

        @Test
        void owner_beats_direction() {
            MaterialRecord m = validInsideMaterial();
            assertThat(GateRules.firstBlockReason(m, TransactionType.ENTRY, 999L, null, true))
                    .contains(BlockReason.OWNER_MISMATCH);
        }
    }
}

