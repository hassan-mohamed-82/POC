package POC.demo.Workflow.Entity;


import POC.demo.common.Enums.ApproverType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "workflow_step_approver")
@Getter
@Setter
@NoArgsConstructor
public class WorkflowStepApprover {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "approver_type", nullable = false)
    private ApproverType approverType;

    @Column(name = "manager_level")
    private Integer managerLevel;

    @Column(name = "emp_id")
    private Long empId;
}