package POC.demo.Request.Repository;


import POC.demo.Request.Entity.WorkRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RequestRepository extends JpaRepository<WorkRequest, Long> {

    List<WorkRequest> findByRequesterIdOrderByIdDesc(Long requesterId);

}