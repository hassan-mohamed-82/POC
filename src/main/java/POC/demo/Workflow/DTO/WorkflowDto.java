package POC.demo.Workflow.DTO;


import POC.demo.common.Enums.ApprovalMode;
import POC.demo.common.Enums.ApproverType;

import java.util.List;
import java.util.Map;

public record WorkflowDto(List<StepDto> steps) {

    public record StepDto(String name,
                          ApprovalMode mode,
                          Integer minApprovals,
                          Map<String, Object> conditions,
                          List<ApproverDto> approvers) {}

    public record ApproverDto(ApproverType type, Integer level, Long empId) {}
}