package POC.demo.Type.repository;

import POC.demo.Type.Entity.RequestType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RequestTypeRepository extends JpaRepository<RequestType, Long> {

    List<RequestType> findByParentIdIsNullOrderByIdAsc();

    List<RequestType> findByParentIdOrderByIdAsc(Long parentId);

    boolean existsByParentId(Long parentId);
}
