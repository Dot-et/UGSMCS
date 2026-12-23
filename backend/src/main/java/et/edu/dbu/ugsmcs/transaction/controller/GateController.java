package et.edu.dbu.ugsmcs.transaction.controller;

import et.edu.dbu.ugsmcs.transaction.dto.GateRequest;
import et.edu.dbu.ugsmcs.transaction.dto.GateResult;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionStatus;
import et.edu.dbu.ugsmcs.transaction.entity.TransactionType;
import et.edu.dbu.ugsmcs.transaction.service.GateService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gate")
/** Gate entry/exit REST endpoints. */
public class GateController {

    private final GateService service;

    public GateController(GateService service) {
        this.service = service;
    }

    @PostMapping("/entry")
    public ResponseEntity<GateResult> entry(@Valid @RequestBody GateRequest request, Authentication authentication) {
        return respond(service.process(request, TransactionType.ENTRY, authentication.getName()));
    }

    @PostMapping("/exit")
    public ResponseEntity<GateResult> exit(@Valid @RequestBody GateRequest request, Authentication authentication) {
        return respond(service.process(request, TransactionType.EXIT, authentication.getName()));
    }

    /** SUCCESS gives 200. A blocked attempt gives 409 with the reason, and the attempt is stored. */
    private static ResponseEntity<GateResult> respond(GateResult result) {
        HttpStatus status = result.status() == TransactionStatus.SUCCESS ? HttpStatus.OK : HttpStatus.CONFLICT;
        return ResponseEntity.status(status).body(result);
    }
}
