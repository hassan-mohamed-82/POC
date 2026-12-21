package POC.demo.Excuse.repository;


import POC.demo.Excuse.Entity.ExcuseRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ExcuseRequestRepository extends JpaRepository<ExcuseRequest, Long> {

    List<ExcuseRequest> findByEmpIdOrderByIdDesc(Long empId);
}