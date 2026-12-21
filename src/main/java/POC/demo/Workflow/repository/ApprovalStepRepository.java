package POC.demo.Workflow.repository;


import POC.demo.Workflow.Entity.ApprovalStep;
import POC.demo.common.Enums.StepStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, Long> {

    List<ApprovalStep> findByRequestKindAndRequestIdOrderByIdAsc(String requestKind, Long requestId);

    List<ApprovalStep> findByApproverIdAndStatusOrderByIdDesc(Long approverId, StepStatus status);

    boolean existsByWorkflowStepIdInAndStatusIn(Collection<Long> workflowStepIds, Collection<StepStatus> statuses);

    // locks every row of the request, so two approvers deciding at the same moment are processed one after the other
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ApprovalStep s where s.requestKind = :kind and s.requestId = :requestId order by s.id")
    List<ApprovalStep> lockAllForRequest(@Param("kind") String kind, @Param("requestId") Long requestId);
}