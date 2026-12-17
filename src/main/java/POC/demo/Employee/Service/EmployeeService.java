package POC.demo.Employee.Service;



import POC.demo.Employee.Controller.EmployeeController;
import POC.demo.Employee.Entity.Employee;
import POC.demo.Employee.repository.EmployeeRepository;
import POC.demo.common.Exception.PocException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository repo;

    public List<Employee> findAll() {
        return repo.findAll(Sort.by("id"));
    }

    public Employee create(EmployeeController.Create req) {
        checkManager(req.managerId());

        Employee employee = new Employee();
        employee.setName(req.name().trim());
        employee.setEmail(req.email());
        employee.setManagerId(req.managerId());

        return repo.save(employee);
    }

    public Employee setActive(Long id, boolean value) {
        Employee employee = get(id);
        employee.setActive(value);

        return repo.save(employee);
    }

    public Employee setManager(Long id, Long managerId) {
        Employee employee = get(id);
        checkManager(managerId);

        employee.setManagerId(managerId);

        return repo.save(employee);
    }

    private Employee get(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new PocException(
                        HttpStatus.NOT_FOUND,
                        "EMPLOYEE_NOT_FOUND",
                        "Employee not found: " + id
                ));
    }

    private void checkManager(Long managerId) {
        if (managerId != null && !repo.existsById(managerId)) {
            throw new PocException(
                    HttpStatus.BAD_REQUEST,
                    "MANAGER_NOT_FOUND",
                    "Manager not found: " + managerId
            );
        }
    }
}
