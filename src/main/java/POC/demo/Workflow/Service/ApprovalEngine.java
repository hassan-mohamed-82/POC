package POC.demo.Workflow.Service;


import POC.demo.Type.Entity.RequestType;
import POC.demo.Type.Service.RequestTypeService;
import POC.demo.Workflow.Entity.ApprovalStep;
import POC.demo.Workflow.Entity.WorkflowDef;
import POC.demo.Workflow.Entity.WorkflowStep;
import POC.demo.Workflow.repository.ApprovalStepRepository;
import POC.demo.Workflow.repository.RequestHandler;
import POC.demo.Workflow.repository.WorkflowDefRepository;
import POC.demo.common.Enums.ApproverType;
import POC.demo.common.Enums.RequestStatus;
import POC.demo.common.Enums.StepStatus;
import POC.demo.common.Exception.PocException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Generic engine: reads the configured flow from the DB and walks the request through it. */
@Service
@Slf4j
public class ApprovalEngine {

    private final ApprovalStepRepository steps;
    private final WorkflowDefRepository defs;
    private final RequestTypeService types;
    private final ApproverResolver resolver;
    private final Map<String, RequestHandler> handlers;

    public ApprovalEngine(ApprovalStepRepository steps, WorkflowDefRepository defs, RequestTypeService types,
                          ApproverResolver resolver, List<RequestHandler> handlerList) {
        this.steps = steps;
        this.defs = defs;
        this.types = types;
        this.resolver = resolver;
        this.handlers = handlerList.stream().collect(Collectors.toMap(RequestHandler::kind, Function.identity()));
    }

    /** Called right after the request is saved as PENDING (same transaction). */
    @Transactional
    public RequestStatus start(String kind, Long requestId, Long requesterId, Long requestTypeId) {
        RequestHandler handler = handler(kind);
        WorkflowDef def = findDefinition(requestTypeId);
        RequestStatus result = advance(handler, kind, requestId, requesterId, def, 0);
        log.info("Started {}:{} workflowDef={} -> {}", kind, requestId, def.getId(), result);
        return result;
    }

    @Transactional
    public ApprovalStep decide(Long stepId, Long actorId, boolean approved, String comment) {
        ApprovalStep probe = steps.findById(stepId).orElseThrow(() ->
                new PocException(HttpStatus.NOT_FOUND, "STEP_NOT_FOUND", "Approval step not found: " + stepId));
        List<ApprovalStep> all = steps.lockAllForRequest(probe.getRequestKind(), probe.getRequestId());
        ApprovalStep row = all.stream().filter(s -> s.getId().equals(stepId)).findFirst().orElseThrow();

        if (!actorId.equals(row.getApproverId())) {
            throw new PocException(HttpStatus.FORBIDDEN, "NOT_STEP_APPROVER", "Only the assigned approver can act on this step");
        }
        if (row.getStatus() != StepStatus.PENDING) {
            throw new PocException(HttpStatus.CONFLICT, "STEP_NOT_PENDING", "This step is no longer pending");
        }

        RequestHandler handler = handler(row.getRequestKind());
        Instant now = Instant.now();
        row.setStatus(approved ? StepStatus.APPROVED : StepStatus.REJECTED);
        row.setComment(clean(comment));
        row.setDecidedAt(now);

        if (!approved) {
            closeOpen(all, now, "Request rejected");
            handler.onRejected(row.getRequestId());
            return row;
        }

        WorkflowDef def = defs.findById(row.getWorkflowDefId()).orElseThrow(() ->
                new PocException(HttpStatus.CONFLICT, "WORKFLOW_NOT_FOUND", "The workflow of this request no longer exists"));
        WorkflowStep step = def.getSteps().stream().filter(s -> s.getId().equals(row.getWorkflowStepId())).findFirst()
                .orElseThrow(() -> new PocException(HttpStatus.CONFLICT, "WORKFLOW_STEP_NOT_FOUND", "Workflow step no longer exists"));
        List<ApprovalStep> sameStep = all.stream()
                .filter(s -> s.getWorkflowStepId().equals(row.getWorkflowStepId()))
                .toList();

        // FULL_CHAIN: hand the request to the next manager up
        Optional<ApprovalStep> next = sameStep.stream()
                .filter(s -> s.getStatus() == StepStatus.WAITING)
                .min(Comparator.comparingInt(ApprovalStep::getSeq));
        if (next.isPresent()) {
            next.get().setStatus(StepStatus.PENDING);
            return row;
        }

        int total = (int) sameStep.stream()
                .filter(s -> s.getStatus() != StepStatus.CANCELLED && s.getStatus() != StepStatus.SKIPPED).count();
        int approvedCount = (int) sameStep.stream().filter(s -> s.getStatus() == StepStatus.APPROVED).count();
        if (!ApprovalRules.isStepComplete(step.getApprovalMode(), step.getMinApprovals(), total, approvedCount)) {
            return row; // لسه مستنيين باقي المعتمدين
        }

        closeOpen(sameStep, now, "Step already satisfied"); // ANY / MIN_COUNT: الباقي يتلغي
        advance(handler, row.getRequestKind(), row.getRequestId(), row.getRequesterId(), def, step.getStepOrder());
        return row;
    }

    /** The owner check is done by the calling module. */
    @Transactional
    public void cancel(String kind, Long requestId, String reason) {
        List<ApprovalStep> all = steps.lockAllForRequest(kind, requestId);
        boolean anyOpen = all.stream().anyMatch(s -> s.getStatus() == StepStatus.PENDING || s.getStatus() == StepStatus.WAITING);
        if (!anyOpen) {
            throw new PocException(HttpStatus.CONFLICT, "APPROVAL_NOT_PENDING", "This request is no longer pending");
        }
        String why = clean(reason);
        closeOpen(all, Instant.now(), why == null ? "Cancelled by requester" : why);
        handler(kind).onCancelled(requestId);
    }

    @Transactional(readOnly = true)
    public List<ApprovalStep> inbox(Long empId) {
        return steps.findByApproverIdAndStatusOrderByIdDesc(empId, StepStatus.PENDING);
    }

    @Transactional(readOnly = true)
    public List<ApprovalStep> trail(String kind, Long requestId) {
        return steps.findByRequestKindAndRequestIdOrderByIdAsc(kind, requestId);
    }

    // ---- internals ----

    /** Walks the steps after {@code afterOrder} until one needs a human; if none does, the request is approved. */
    private RequestStatus advance(RequestHandler handler, String kind, Long requestId, Long requesterId,
                                  WorkflowDef def, int afterOrder) {
        Map<String, Object> facts = handler.conditionFacts(requestId);
        Instant now = Instant.now();

        for (WorkflowStep step : def.getSteps()) {
            if (step.getStepOrder() <= afterOrder) {
                continue;
            }
            if (!ConditionEvaluator.matches(step.getConditions(), facts)) {
                steps.save(row(kind, requestId, requesterId, def, step, 1, null, StepStatus.SKIPPED, "Condition not met", now));
                continue;
            }
            List<Long> approvers = resolver.resolve(step, requesterId);
            if (approvers.isEmpty()) {
                steps.save(row(kind, requestId, requesterId, def, step, 1, null, StepStatus.SKIPPED, "No eligible approver", now));
                continue;
            }
            boolean chain = step.getApprovers().stream().anyMatch(a -> a.getApproverType() == ApproverType.FULL_CHAIN);
            int seq = 1;
            for (Long approverId : approvers) {
                StepStatus status = chain && seq > 1 ? StepStatus.WAITING : StepStatus.PENDING;
                steps.save(row(kind, requestId, requesterId, def, step, seq++, approverId, status, null, now));
            }
            return RequestStatus.PENDING;
        }

        handler.onApproved(requestId);
        return RequestStatus.APPROVED;
    }

    private WorkflowDef findDefinition(Long requestTypeId) {
        for (RequestType t : types.lineage(requestTypeId)) {
            Optional<WorkflowDef> def = defs.findByRequestTypeId(t.getId());
            if (def.isPresent()) {
                return def.get();
            }
        }
        throw new PocException(HttpStatus.CONFLICT, "WORKFLOW_NOT_CONFIGURED",
                "No workflow is configured for this request type (or any of its parents)");
    }

    private static ApprovalStep row(String kind, Long requestId, Long requesterId, WorkflowDef def, WorkflowStep step,
                                    int seq, Long approverId, StepStatus status, String comment, Instant now) {
        ApprovalStep s = new ApprovalStep();
        s.setRequestKind(kind);
        s.setRequestId(requestId);
        s.setRequesterId(requesterId);
        s.setWorkflowDefId(def.getId());
        s.setWorkflowStepId(step.getId());
        s.setStepOrder(step.getStepOrder());
        s.setSeq(seq);
        s.setApproverId(approverId);
        s.setStatus(status);
        s.setComment(comment);
        s.setCreatedAt(now);
        s.setDecidedAt(status == StepStatus.SKIPPED ? now : null);
        return s;
    }

    private static void closeOpen(List<ApprovalStep> rows, Instant now, String why) {
        for (ApprovalStep s : rows) {
            if (s.getStatus() == StepStatus.PENDING || s.getStatus() == StepStatus.WAITING) {
                s.setStatus(StepStatus.CANCELLED);
                s.setComment(why);
                s.setDecidedAt(now);
            }
        }
    }

    private RequestHandler handler(String kind) {
        RequestHandler h = handlers.get(kind);
        if (h == null) {
            throw new IllegalStateException("No RequestHandler registered for " + kind);
        }
        return h;
    }

    private static String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}