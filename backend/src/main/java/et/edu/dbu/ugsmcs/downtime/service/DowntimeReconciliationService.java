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
import et.edu.dbu.ugsmcs.material.entity.LifecycleStatus;
import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.material.repository.MaterialRecordRepository;
import et.edu.dbu.ugsmcs.shared.exception.BusinessRuleException;
import et.edu.dbu.ugsmcs.shared.exception.DuplicateResourceException;
import et.edu.dbu.ugsmcs.shared.exception.ResourceNotFoundException;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DowntimeReconciliationService {

    private final DowntimeRecordRepository repository;
    private final MaterialRecordRepository materialRepository;
    private final MaterialTransactionRepository transactionRepository;
    private final AuditService auditService;
    private final Clock clock;

    public DowntimeReconciliationService(DowntimeRecordRepository repository,
                                         MaterialRecordRepository materialRepository,
                                         MaterialTransactionRepository transactionRepository,
                                         AuditService auditService,
                                         Clock clock) {
        this.repository = repository;
        this.materialRepository = materialRepository;
        this.transactionRepository = transactionRepository;
        this.auditService = auditService;
        this.clock = clock;
    }

    @Transactional
    public DowntimeRecordResponse submit(DowntimeRecordInput input, String actor) {
        String ref = input.downtimeReferenceNo().trim();
        if (repository.findByDowntimeReferenceNo(ref).isPresent()) {
            throw new DuplicateResourceException("Downtime reference number already exists: " + ref);
        }
        MaterialRecord material = materialRepository.findById(input.materialId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Material record not found: " + input.materialId()));

        DowntimeRecord record = new DowntimeRecord(ref, material,
                input.movementType(), actor, input.originalDateTime(), input.notes());
        DowntimeRecord saved = repository.save(record);

        auditService.record(actor, "DOWNTIME_RECORD_SUBMITTED", "DowntimeRecord",
                saved.getId(), null, ref,
                "Material " + material.getId() + " " + input.movementType());

        return DowntimeRecordResponse.from(saved);
    }

    @Transactional
    public DowntimeRecordResponse approve(Long id, String admin, String note) {
        DowntimeRecord record = getPendingApproval(id);
        record.setApprovalStatus(DowntimeApprovalStatus.APPROVED);
        record.setApprovedBy(admin);
        record.setApprovedAt(clock.instant());
        DowntimeRecord saved = repository.save(record);

        auditService.record(admin, "DOWNTIME_RECORD_APPROVED", "DowntimeRecord",
                saved.getId(), "PENDING", "APPROVED", note);

        return DowntimeRecordResponse.from(saved);
    }

    @Transactional
    public DowntimeRecordResponse rejectApproval(Long id, String admin, String note) {
        DowntimeRecord record = getPendingApproval(id);
        record.setApprovalStatus(DowntimeApprovalStatus.REJECTED);
        record.setApprovedBy(admin);
        record.setApprovedAt(clock.instant());
        record.setReconciliationStatus(ReconciliationStatus.REJECTED);
        DowntimeRecord saved = repository.save(record);

        auditService.record(admin, "DOWNTIME_RECORD_REJECTED", "DowntimeRecord",
                saved.getId(), "PENDING", "REJECTED", note);

        return DowntimeRecordResponse.from(saved);
    }

    @Transactional
    public DowntimeRecordResponse reconcile(Long id, String actor, String note) {
        DowntimeRecord record = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Downtime record not found: " + id));

        if (record.getApprovalStatus() != DowntimeApprovalStatus.APPROVED) {
            throw new BusinessRuleException(
                    "Downtime record must be APPROVED before reconciliation. Current: "
                            + record.getApprovalStatus());
        }
        if (record.getReconciliationStatus() != ReconciliationStatus.PENDING) {
            throw new BusinessRuleException(
                    "Downtime record already reconciled or rejected. Current: "
                            + record.getReconciliationStatus());
        }

        MaterialRecord material = record.getMaterial();
        if (material == null) {
            throw new BusinessRuleException("Downtime record has no linked material");
        }
        if (!material.isActive()) {
            throw new BusinessRuleException("Material record is inactive");
        }
        if (material.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BusinessRuleException("Material record is not APPROVED");
        }
        if (material.getLifecycleStatus() != LifecycleStatus.ACTIVE) {
            throw new BusinessRuleException("Material record is not ACTIVE");
        }

        TransactionType type = record.getMovementType();
        CurrentStatus expectedCurrent = type == TransactionType.ENTRY
                ? CurrentStatus.OUTSIDE : CurrentStatus.INSIDE;
        if (material.getCurrentStatus() != expectedCurrent) {
            throw new BusinessRuleException(
                    "Material is " + material.getCurrentStatus()
                    + " but " + type + " requires " + expectedCurrent
                    + " ? reconciliation would create inconsistent state");
        }

        material.setCurrentStatus(type == TransactionType.ENTRY
                ? CurrentStatus.INSIDE : CurrentStatus.OUTSIDE);
        materialRepository.save(material);

        MaterialTransaction tx = MaterialTransaction.gate(
                material, material.getId(), type,
                TransactionStatus.SUCCESS, null,
                material.getOwnerPerson(), material.getOwnerEntity(), null,
                actor, record.getOriginalDateTime(),
                true, true, "Reconciled from downtime reference " + record.getDowntimeReferenceNo());
        tx.setDowntimeReferenceNo(record.getDowntimeReferenceNo());
        transactionRepository.save(tx);

        record.setReconciliationStatus(ReconciliationStatus.RECONCILED);
        record.setReconciledBy(actor);
        record.setReconciledAt(clock.instant());
        record.setReconciliationNote(note);
        DowntimeRecord saved = repository.save(record);

        auditService.record(actor, "DOWNTIME_RECORD_RECONCILED", "DowntimeRecord",
                saved.getId(), "APPROVED", "RECONCILED",
                "Transaction " + tx.getId() + " created");

        return DowntimeRecordResponse.from(saved);
    }

    @Transactional
    public DowntimeRecordResponse rejectReconciliation(Long id, String admin, String note) {
        DowntimeRecord record = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Downtime record not found: " + id));
        if (record.getReconciliationStatus() != ReconciliationStatus.PENDING) {
            throw new BusinessRuleException("Downtime record is not PENDING");
        }
        record.setReconciliationStatus(ReconciliationStatus.REJECTED);
        record.setReconciledBy(admin);
        record.setReconciledAt(clock.instant());
        record.setReconciliationNote(note);
        DowntimeRecord saved = repository.save(record);

        auditService.record(admin, "DOWNTIME_RECORD_RECONCILIATION_REJECTED", "DowntimeRecord",
                saved.getId(), "PENDING", "REJECTED", note);

        return DowntimeRecordResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DowntimeRecordResponse> listPendingApproval() {
        return repository.findByApprovalStatusOrderByOriginalDateTimeDesc(
                DowntimeApprovalStatus.PENDING).stream()
                .map(DowntimeRecordResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DowntimeRecordResponse> listPendingReconciliation() {
        return repository.findByReconciliationStatusOrderByOriginalDateTimeDesc(
                ReconciliationStatus.PENDING).stream()
                .map(DowntimeRecordResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<DowntimeRecordResponse> listByOfficer(String officerId) {
        return repository.findByOfficerIdOrderByOriginalDateTimeDesc(officerId).stream()
                .map(DowntimeRecordResponse::from).toList();
    }

    private DowntimeRecord getPendingApproval(Long id) {
        DowntimeRecord record = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Downtime record not found: " + id));
        if (record.getApprovalStatus() != DowntimeApprovalStatus.PENDING) {
            throw new BusinessRuleException(
                    "Downtime record is not PENDING approval. Current: " + record.getApprovalStatus());
        }
        return record;
    }
}
