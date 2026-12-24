package POC.demo.Request.Service;


import POC.demo.Employee.Entity.Employee;
import POC.demo.Employee.repository.EmployeeRepository;
import POC.demo.Request.Entity.WorkRequest;
import POC.demo.Request.Repository.RequestRepository;
import POC.demo.Request.dto.CreateRequestDto;
import POC.demo.Request.dto.RequestResponse;
import POC.demo.Type.Service.RequestTypeService;
import POC.demo.Workflow.Service.ApprovalEngine;
import POC.demo.common.Enums.RequestStatus;
import POC.demo.common.Exception.PocException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RequestService {

    private final RequestRepository repo;
    private final EmployeeRepository employees;
    private final RequestTypeService types;
    private final RequestFieldService fields;
    private final ApprovalEngine engine;

    /** Saves the request as PENDING and starts its approval flow in ONE transaction. */
    @Transactional
    public RequestResponse submit(Long empId, CreateRequestDto dto) {
        Employee emp = employees.findById(empId).filter(Employee::isActive).orElseThrow(() ->
                new PocException(HttpStatus.FORBIDDEN, "NOT_AN_ACTIVE_EMPLOYEE", "Unknown or inactive employee: " + empId));
        String typeName = types.get(dto.requestTypeId()).getName();

        WorkRequest r = new WorkRequest();
        r.setRequestTypeId(dto.requestTypeId());
        r.setRequesterId(emp.getId());
        r.setFieldValues(fields.validate(dto.requestTypeId(), dto.fieldValues()));
        r.setStatus(RequestStatus.PENDING);
        r.setCreatedAt(Instant.now());
        r = repo.saveAndFlush(r);

        engine.start(r.getId()); // ممكن يوافق تلقائيًا لو مفيش خطوات محتاجة حد
        return toResponse(r, typeName);
    }

    @Transactional
    public void cancel(Long empId, Long id, String reason) {
        WorkRequest r = getOrThrow(id);
        if (!r.getRequesterId().equals(empId)) {
            throw new PocException(HttpStatus.FORBIDDEN, "NOT_REQUEST_OWNER", "Only the requester can cancel this request");
        }
        engine.cancel(id, reason);
    }

    @Transactional(readOnly = true)
    public List<RequestResponse> mine(Long empId) {
        Map<Long, String> names = new HashMap<>();
        return repo.findByRequesterIdOrderByIdDesc(empId).stream()
                .map(r -> toResponse(r, names.computeIfAbsent(r.getRequestTypeId(), id -> types.get(id).getName())))
                .toList();
    }

    @Transactional(readOnly = true)
    public RequestResponse findById(Long id) {
        WorkRequest r = getOrThrow(id);
        return toResponse(r, types.get(r.getRequestTypeId()).getName());
    }

    private WorkRequest getOrThrow(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new PocException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND", "Request not found: " + id));
    }

    private static RequestResponse toResponse(WorkRequest r, String typeName) {
        return new RequestResponse(r.getId(), r.getRequestTypeId(), typeName, r.getRequesterId(),
                r.getFieldValues(), r.getStatus(), r.getCreatedAt(), r.getCompletedAt());
    }
}