package POC.demo.Workflow.Controller;

import POC.demo.Workflow.Entity.ApprovalStep;
import POC.demo.Workflow.Service.ApprovalEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/approvals")
@RequiredArgsConstructor
public class ApprovalController {

    private final ApprovalEngine engine;

    @GetMapping("/inbox")
    public List<ApprovalStep> inbox(@RequestHeader("X-Employee-Id") Long empId) {
        return engine.inbox(empId);
    }

    @PostMapping("/{stepId}/decision")
    public ApprovalStep decide(@RequestHeader("X-Employee-Id") Long empId,
                               @PathVariable Long stepId,
                               @RequestParam boolean approved,
                               @RequestParam(required = false) String comment) {
        return engine.decide(stepId, empId, approved, comment);
    }

    @GetMapping("/{kind}/{requestId}/trail")
    public List<ApprovalStep> trail(@PathVariable String kind, @PathVariable Long requestId) {
        return engine.trail(kind.toUpperCase(), requestId);
    }
}