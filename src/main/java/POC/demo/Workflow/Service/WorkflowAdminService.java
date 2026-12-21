package POC.demo.Workflow.Service;


import POC.demo.Employee.repository.EmployeeRepository;
import POC.demo.Type.Entity.RequestType;
import POC.demo.Type.Service.RequestTypeService;
import POC.demo.Workflow.DTO.WorkflowDto;
import POC.demo.Workflow.Entity.WorkflowDef;
import POC.demo.Workflow.Entity.WorkflowStep;
import POC.demo.Workflow.Entity.WorkflowStepApprover;
import POC.demo.Workflow.repository.ApprovalStepRepository;
import POC.demo.Workflow.repository.RequestHandler;
import POC.demo.Workflow.repository.WorkflowDefRepository;
import POC.demo.common.Enums.ApprovalMode;
import POC.demo.common.Enums.StepStatus;
import POC.demo.common.Exception.PocException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class WorkflowAdminService {

    private final WorkflowDefRepository defs;
    private final RequestTypeService types;
    private final EmployeeRepository employees;
    private final ApprovalStepRepository approvalSteps;
    private final List<RequestHandler> handlers;

    @Transactional(readOnly = true)
    public WorkflowDto get(Long requestTypeId) {
        types.get(requestTypeId);
        WorkflowDef def = defs.findByRequestTypeId(requestTypeId).orElseThrow(() -> new PocException(
                HttpStatus.NOT_FOUND, "WORKFLOW_NOT_FOUND",
                "No workflow is defined directly on this type (it may inherit its parent's)"));
        return toDto(def);
    }

    /** Replaces the whole flow of a request type (creates it if missing). */
    @Transactional
    public WorkflowDto replace(Long requestTypeId, WorkflowDto dto) {
        RequestType root = types.root(requestTypeId);
        Set<String> allowedFields = handlerFor(root.getCode()).conditionFields();
        validate(dto, allowedFields);

        WorkflowDef def = defs.findByRequestTypeId(requestTypeId).orElseGet(() -> {
            WorkflowDef d = new WorkflowDef();
            d.setRequestTypeId(requestTypeId);
            return d;
        });
        assertNotInUse(def);

        def.getSteps().clear();
        int order = 1;
        for (WorkflowDto.StepDto s : dto.steps()) {
            WorkflowStep step = new WorkflowStep();
            step.setStepOrder(order++);
            step.setName(s.name().trim());
            step.setApprovalMode(s.mode());
            step.setMinApprovals(s.mode() == ApprovalMode.MIN_COUNT ? s.minApprovals() : null);
            step.setConditions(s.conditions() == null || s.conditions().isEmpty() ? null : s.conditions());
            for (WorkflowDto.ApproverDto a : s.approvers()) {
                WorkflowStepApprover ap = new WorkflowStepApprover();
                ap.setApproverType(a.type());
                ap.setManagerLevel(a.level());
                ap.setEmpId(a.empId());
                step.getApprovers().add(ap);
            }
            def.getSteps().add(step);
        }
        return toDto(defs.save(def));
    }

    @Transactional
    public void delete(Long requestTypeId) {
        WorkflowDef def = defs.findByRequestTypeId(requestTypeId).orElseThrow(() ->
                new PocException(HttpStatus.NOT_FOUND, "WORKFLOW_NOT_FOUND", "No workflow on this type"));
        assertNotInUse(def);
        defs.delete(def);
    }

    // ---- helpers ----

    private RequestHandler handlerFor(String kind) {
        return handlers.stream().filter(h -> h.kind().equals(kind)).findFirst().orElseThrow(() ->
                new PocException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_REQUEST_TYPE",
                        "No handler for request kind: " + kind));
    }

    // no versioning: a flow can't be changed while requests are still running on it
    private void assertNotInUse(WorkflowDef def) {
        if (def.getId() == null || def.getSteps().isEmpty()) {
            return;
        }
        List<Long> stepIds = def.getSteps().stream().map(WorkflowStep::getId).toList();
        if (approvalSteps.existsByWorkflowStepIdInAndStatusIn(stepIds, List.of(StepStatus.PENDING, StepStatus.WAITING))) {
            throw new PocException(HttpStatus.CONFLICT, "WORKFLOW_IN_USE",
                    "There are requests still waiting on this workflow; try again when they are finished");
        }
    }

    private void validate(WorkflowDto dto, Set<String> allowedFields) {
        if (dto == null || dto.steps() == null) {
            throw invalid("steps is required (an empty list means auto-approve)");
        }
        int i = 0;
        for (WorkflowDto.StepDto s : dto.steps()) {
            i++;
            String where = "step " + i + ": ";
            if (s.name() == null || s.name().isBlank()) {
                throw invalid(where + "name is required");
            }
            if (s.mode() == null) {
                throw invalid(where + "mode is required (ALL / ANY / MIN_COUNT)");
            }
            if (s.mode() == ApprovalMode.MIN_COUNT && (s.minApprovals() == null || s.minApprovals() < 1)) {
                throw invalid(where + "minApprovals >= 1 is required for MIN_COUNT");
            }
            if (s.approvers() == null || s.approvers().isEmpty()) {
                throw invalid(where + "at least one approver is required");
            }
            for (WorkflowDto.ApproverDto a : s.approvers()) {
                if (a.type() == null) {
                    throw invalid(where + "approver type is required");
                }
                switch (a.type()) {
                    case MANAGER_LEVEL -> {
                        if (a.level() == null || a.level() < 1) {
                            throw invalid(where + "MANAGER_LEVEL needs level >= 1");
                        }
                    }
                    case SPECIFIC_EMPLOYEE -> {
                        if (a.empId() == null || !employees.existsById(a.empId())) {
                            throw invalid(where + "SPECIFIC_EMPLOYEE needs an existing empId");
                        }
                    }
                    case FULL_CHAIN -> {
                        if (a.level() != null && a.level() < 1) {
                            throw invalid(where + "FULL_CHAIN level must be >= 1 (or null for all managers)");
                        }
                        if (s.approvers().size() != 1) {
                            throw invalid(where + "FULL_CHAIN must be the only approver of its step");
                        }
                        if (s.mode() != ApprovalMode.ALL) {
                            throw invalid(where + "FULL_CHAIN requires mode ALL");
                        }
                    }
                }
            }
            try {
                for (String field : ConditionEvaluator.fieldsOf(s.conditions())) {
                    if (!allowedFields.contains(field)) {
                        throw invalid(where + "unknown condition field '" + field + "'. Allowed: " + allowedFields);
                    }
                }
            } catch (IllegalArgumentException e) {
                throw invalid(where + e.getMessage());
            }
        }
    }

    private static PocException invalid(String message) {
        return new PocException(HttpStatus.BAD_REQUEST, "INVALID_WORKFLOW", message);
    }

    private static WorkflowDto toDto(WorkflowDef def) {
        return new WorkflowDto(def.getSteps().stream()
                .map(s -> new WorkflowDto.StepDto(s.getName(), s.getApprovalMode(), s.getMinApprovals(), s.getConditions(),
                        s.getApprovers().stream()
                                .map(a -> new WorkflowDto.ApproverDto(a.getApproverType(), a.getManagerLevel(), a.getEmpId()))
                                .toList()))
                .toList());
    }
}