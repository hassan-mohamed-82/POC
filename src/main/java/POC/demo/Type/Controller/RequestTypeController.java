package POC.demo.Type.Controller;

import POC.demo.Type.DTO.RequestTypeRequest;
import POC.demo.Type.DTO.RequestTypeResponse;
import POC.demo.Type.Service.RequestTypeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/request-types")
@RequiredArgsConstructor
public class RequestTypeController {

    private final RequestTypeService service;

    @GetMapping
    public List<RequestTypeResponse> findAll() {
        return service.findAll();
    }

    @GetMapping("/roots")
    public List<RequestTypeResponse> findRoots() {
        return service.findRoots();
    }

    @GetMapping("/{id}")
    public RequestTypeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/{id}/children")
    public List<RequestTypeResponse> findChildren(@PathVariable Long id) {
        return service.findChildren(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RequestTypeResponse create(
            @Valid @RequestBody RequestTypeRequest req
    ) {
        return service.create(req);
    }

    @PutMapping("/{id}")
    public RequestTypeResponse update(
            @PathVariable Long id,
            @Valid @RequestBody RequestTypeRequest req
    ) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}

