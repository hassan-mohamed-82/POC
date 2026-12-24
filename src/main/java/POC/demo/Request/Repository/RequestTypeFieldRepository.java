package POC.demo.Request.Repository;


import POC.demo.Request.Entity.RequestTypeField;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestTypeFieldRepository extends JpaRepository<RequestTypeField, Long> {

    List<RequestTypeField> findByRequestTypeIdOrderByIdAsc(Long requestTypeId);
}