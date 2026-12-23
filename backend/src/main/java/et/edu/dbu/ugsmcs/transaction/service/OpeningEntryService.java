package et.edu.dbu.ugsmcs.transaction.service;

import et.edu.dbu.ugsmcs.material.entity.MaterialRecord;
import et.edu.dbu.ugsmcs.transaction.entity.MaterialTransaction;
import et.edu.dbu.ugsmcs.transaction.repository.MaterialTransactionRepository;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
/** Opening entry creation service for approved materials. */
public class OpeningEntryService {

    private final MaterialTransactionRepository repository;
    private final Clock clock;

    public OpeningEntryService(MaterialTransactionRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    /** An approved record that starts INSIDE needs a first entry so its history is complete. */
    @Transactional
    public MaterialTransaction record(MaterialRecord material, String actor) {
        return repository.save(MaterialTransaction.opening(material, actor, clock.instant()));
    }
}
