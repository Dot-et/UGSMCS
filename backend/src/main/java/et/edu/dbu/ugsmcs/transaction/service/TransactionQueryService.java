package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.transaction.dto.TransactionResponse;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Read-only history (UC-09). */
@Service
/** Transaction history query service (FR-3.10). */
public class TransactionQueryService {

    private final MaterialTransactionRepository repository;

    public TransactionQueryService(MaterialTransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> history(Long materialId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        if (materialId != null) {
            return repository.findByMaterial(materialId, PageRequest.of(safePage, safeSize))
                    .stream().map(TransactionResponse::from).toList();
        }
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "transactionTime"));
        return repository.findAll(pageable).getContent().stream().map(TransactionResponse::from).toList();
    }

    /** FR-3.10.8: search by person (as owner or as carrier). */
    @Transactional(readOnly = true)
    public List<TransactionResponse> historyByPerson(Long personId, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        return repository.findByPersonIdOrCarrierId(personId,
                PageRequest.of(safePage, safeSize))
                .stream().map(TransactionResponse::from).toList();
    }
}

