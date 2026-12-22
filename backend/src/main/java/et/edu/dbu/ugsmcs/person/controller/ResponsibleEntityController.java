package et.edu.dbu.ugsmcs.person.controller;

import et.edu.dbu.ugsmcs.person.dto.EntityRequest;
import et.edu.dbu.ugsmcs.person.dto.EntityResponse;
import et.edu.dbu.ugsmcs.person.service.ResponsibleEntityService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ResponsibleEntityController {

    private final ResponsibleEntityService service;

    public ResponsibleEntityController(ResponsibleEntityService service) {
        this.service = service;
    }

    @GetMapping("/api/entities")
    public List<EntityResponse> list() {
        return service.findAll();
    }

    @PostMapping("/api/admin/entities")
    @ResponseStatus(HttpStatus.CREATED)
    public EntityResponse create(@Valid @RequestBody EntityRequest request, Authentication authentication) {
        return service.create(request, authentication.getName());
    }
}