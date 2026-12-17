package POC.demo.Employee.Controller;



import POC.demo.Employee.Entity.Employee;
import POC.demo.Employee.Service.EmployeeService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {

    public record Create(
            @NotBlank String name,
            String email,
            Long managerId
    ) {}

    private final EmployeeService service;

    @GetMapping
    public List<Employee> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Employee create(@Valid @RequestBody Create req) {
        return service.create(req);
    }

    @PutMapping("/{id}/active")
    public Employee setActive(
            @PathVariable Long id,
            @RequestParam boolean value
    ) {
        return service.setActive(id, value);
    }

    @PutMapping("/{id}/manager")
    public Employee setManager(
            @PathVariable Long id,
            @RequestParam(required = false) Long managerId
    ) {
        return service.setManager(id, managerId);
    }
}
