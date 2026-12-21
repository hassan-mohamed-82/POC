package POC.demo.Workflow.Entity;

import POC.demo.common.Enums.StepStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "approval_step")
@Getter
@Setter
@NoArgsConstructor
public class ApprovalStep {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_kind", nullable = false)
    private String requestKind;

    @Column(name = "request_id", nullable = false)
    private Long requestId;

    @Column(name = "requester_id", nullable = false)
    private Long requesterId;

    @Column(name = "workflow_def_id", nullable = false)
    private Long workflowDefId;

    @Column(name = "workflow_step_id", nullable = false)
    private Long workflowStepId;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(nullable = false)
    private int seq;

    @Column(name = "approver_id")
    private Long approverId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StepStatus status;

    private String comment;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;
}