package et.edu.dbu.ugsmcs.transaction.controller;

import et.edu.dbu.ugsmcs.transaction.dto.TransactionResponse;
import et.edu.dbu.ugsmcs.transaction.service.TransactionQueryService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transactions")
/** Transaction history REST endpoints. */
public class TransactionController {

    private final TransactionQueryService service;

    public TransactionController(TransactionQueryService service) {
        this.service = service;
    }

    @GetMapping
    public List<TransactionResponse> history(@RequestParam(required = false) Long materialId,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "50") int size) {
        return service.history(materialId, page, size);
    }

    /** FR-3.10.8: search by person (owner or carrier). */
    @GetMapping("/by-person/{personId}")
    public List<TransactionResponse> historyByPerson(@PathVariable Long personId,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "50") int size) {
        return service.historyByPerson(personId, page, size);
    }
}


