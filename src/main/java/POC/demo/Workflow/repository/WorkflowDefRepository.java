package POC.demo.Workflow.repository;

import POC.demo.Workflow.Entity.WorkflowDef;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WorkflowDefRepository extends JpaRepository<WorkflowDef, Long> {

    Optional<WorkflowDef> findByRequestTypeId(Long requestTypeId);
}
