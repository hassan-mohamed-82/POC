package POC.demo.Workflow.Service;



import POC.demo.common.Enums.ApprovalMode;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Pure rules (no Spring, no DB) so they are easy to test. */
public final class ApprovalRules {

    private ApprovalRules() {}

    public record Node(Long id, Long managerId, boolean active) {}

    /**
     * Active managers above {@code empId}, nearest first. Inactive managers are skipped (not counted),
     * cycles are cut, {@code max == null} means "all the way up".
     */
    public static List<Long> activeManagers(Long empId, Function<Long, Node> lookup, Integer max) {
        List<Long> out = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        visited.add(empId);
        Node current = lookup.apply(empId);
        int depth = 0;
        while (current != null && current.managerId() != null && depth++ < 50) {
            Long managerId = current.managerId();
            if (!visited.add(managerId)) {
                break; // cycle
            }
            Node manager = lookup.apply(managerId);
            if (manager == null) {
                break;
            }
            if (manager.active()) {
                out.add(managerId);
                if (max != null && out.size() >= max) {
                    break;
                }
            }
            current = manager;
        }
        return out;
    }

    /** {@code total} = approvers of the step that were not skipped/cancelled. */
    public static boolean isStepComplete(ApprovalMode mode, Integer minApprovals, int total, int approved) {
        return switch (mode) {
            case ALL -> approved >= total;
            case ANY -> approved >= 1;
            case MIN_COUNT -> approved >= Math.min(minApprovals == null ? total : minApprovals, total);
        };
    }
}