package POC.demo.Workflow.Service;



import POC.demo.Employee.repository.EmployeeRepository;
import POC.demo.Workflow.Entity.WorkflowStep;
import POC.demo.Workflow.Entity.WorkflowStepApprover;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class ApproverResolver {

    private final EmployeeRepository employees;

    /** Employees who must decide this step, in order (the order matters only for FULL_CHAIN). */
    public List<Long> resolve(WorkflowStep step, Long requesterId) {
        Function<Long, ApprovalRules.Node> lookup = id -> employees.findById(id)
                .map(e -> new ApprovalRules.Node(e.getId(), e.getManagerId(), e.isActive()))
                .orElse(null);

        Set<Long> result = new LinkedHashSet<>();
        for (WorkflowStepApprover a : step.getApprovers()) {
            switch (a.getApproverType()) {
                case MANAGER_LEVEL -> {
                    Integer level = a.getManagerLevel();
                    if (level != null && level >= 1) {
                        List<Long> chain = ApprovalRules.activeManagers(requesterId, lookup, level);
                        if (chain.size() >= level) {
                            result.add(chain.get(level - 1));
                        }
                    }
                }
                case FULL_CHAIN -> result.addAll(ApprovalRules.activeManagers(requesterId, lookup, a.getManagerLevel()));
                case SPECIFIC_EMPLOYEE -> {
                    if (a.getEmpId() != null) {
                        ApprovalRules.Node n = lookup.apply(a.getEmpId());
                        if (n != null && n.active()) {
                            result.add(n.id());
                        }
                    }
                }
            }
        }
        result.remove(requesterId); // صاحب الطلب ما يوافقش على طلب نفسه
        return new ArrayList<>(result);
    }
}