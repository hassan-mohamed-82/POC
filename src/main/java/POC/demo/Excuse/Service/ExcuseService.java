package POC.demo.Excuse.Service;


import POC.demo.Employee.Entity.Employee;
import POC.demo.Employee.repository.EmployeeRepository;
import POC.demo.Excuse.Entity.ExcuseRequest;
import POC.demo.Excuse.repository.ExcuseRequestRepository;
import POC.demo.Type.Service.RequestTypeService;
import POC.demo.Workflow.Service.ApprovalEngine;
import POC.demo.common.Enums.RequestStatus;
import POC.demo.common.Exception.PocException;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExcuseService {

    public static final String KIND = "EXCUSE";

    public record Create(@NotNull Long requestTypeId,
                         @NotNull LocalDate excuseDate,
                         @NotNull LocalTime fromTime,
                         @NotNull LocalTime toTime,
                         @Size(max = 500) String reason) {}

    private final ExcuseRequestRepository repo;
    private final EmployeeRepository employees;
    private final RequestTypeService types;
    private final ApprovalEngine engine;

    @Transactional
    public ExcuseRequest submit(Long empId, Create req) {
        Employee emp = employees.findById(empId).filter(Employee::isActive).orElseThrow(() ->
                new PocException(HttpStatus.FORBIDDEN, "NOT_AN_ACTIVE_EMPLOYEE", "Unknown or inactive employee: " + empId));
        if (!req.toTime().isAfter(req.fromTime())) {
            throw new PocException(HttpStatus.BAD_REQUEST, "INVALID_TIME_RANGE", "toTime must be after fromTime");
        }
        if (!KIND.equals(types.root(req.requestTypeId()).getCode())) {
            throw new PocException(HttpStatus.BAD_REQUEST, "WRONG_REQUEST_TYPE", "Request type is not an excuse type");
        }

        ExcuseRequest r = new ExcuseRequest();
        r.setEmpId(emp.getId());
        r.setRequestTypeId(req.requestTypeId());
        r.setExcuseDate(req.excuseDate());
        r.setFromTime(req.fromTime());
        r.setToTime(req.toTime());
        r.setReason(req.reason());
        r.setStatus(RequestStatus.PENDING);
        r.setCreatedAt(Instant.now());
        r = repo.saveAndFlush(r);

        engine.start(KIND, r.getId(), emp.getId(), r.getRequestTypeId());
        return r;
    }

    @Transactional
    public void cancel(Long empId, Long id, String reason) {
        ExcuseRequest r = repo.findById(id).orElseThrow(() ->
                new PocException(HttpStatus.NOT_FOUND, "EXCUSE_NOT_FOUND", "Excuse request not found: " + id));
        if (!r.getEmpId().equals(empId)) {
            throw new PocException(HttpStatus.FORBIDDEN, "NOT_REQUEST_OWNER", "Only the requester can cancel this request");
        }
        engine.cancel(KIND, id, reason);
    }

    @Transactional(readOnly = true)
    public List<ExcuseRequest> mine(Long empId) {
        return repo.findByEmpIdOrderByIdDesc(empId);
    }
}