package et.edu.dbu.ugsmcs.person.controller;

import et.edu.dbu.ugsmcs.person.dto.PersonRequest;
import et.edu.dbu.ugsmcs.person.dto.PersonResponse;
import et.edu.dbu.ugsmcs.person.dto.PersonUpdateRequest;
import et.edu.dbu.ugsmcs.person.service.PersonService;
import et.edu.dbu.ugsmcs.shared.service.FileStorageService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class PersonController {

    private final PersonService service;
    private final FileStorageService fileStorage;

    public PersonController(PersonService service, FileStorageService fileStorage) {
        this.service = service;
        this.fileStorage = fileStorage;
    }

    @PostMapping("/api/persons")
    @ResponseStatus(HttpStatus.CREATED)
    public PersonResponse register(@Valid @RequestBody PersonRequest request, Authentication authentication) {
        return service.register(request, authentication.getName());
    }

    @GetMapping("/api/persons")
    public List<PersonResponse> search(@RequestParam(required = false) String q) {
        return service.search(q);
    }

    @GetMapping("/api/persons/{id}")
    public PersonResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/api/persons/{id}")
    public PersonResponse update(@PathVariable Long id, @Valid @RequestBody PersonUpdateRequest request,
                                 Authentication authentication) {
        return service.update(id, request, authentication.getName());
    }

    @PostMapping("/api/admin/persons/{id}/deactivate")
    public PersonResponse deactivate(@PathVariable Long id, Authentication authentication) {
        return service.deactivate(id, authentication.getName());
    }

    /** FR-3.2.19 ? store the person photograph. */
    @PostMapping(value = "/api/persons/{id}/photograph", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> uploadPhoto(@PathVariable Long id,
                                            @RequestParam("file") MultipartFile file,
                                            Authentication auth) {
        String reference = fileStorage.storePersonPhoto(id, file);
        service.setPhotograph(id, reference);
        return ResponseEntity.noContent().build();
    }

    /** FR-3.3.7 ? serve the photograph to the gate UI. */
    @GetMapping("/api/persons/{id}/photograph")
    public ResponseEntity<byte[]> getPhoto(@PathVariable Long id) {
        PersonResponse p = service.findById(id);
        if (!p.hasPhoto()) return ResponseEntity.notFound().build();
        // read via the same service ? but the reference is only accessible via the entity;
        // we re-query the entity's reference
        return service.findById(id) == null ? ResponseEntity.notFound().build()
            : service.getPhotograph(id)
                .map(bytes -> ResponseEntity.ok()
                        .contentType(MediaType.IMAGE_JPEG)
                        .body(bytes))
                .orElse(ResponseEntity.notFound().build());
    }
}

