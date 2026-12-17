package POC.demo.Type.Service;



import POC.demo.Type.DTO.RequestTypeRequest;
import POC.demo.Type.DTO.RequestTypeResponse;
import POC.demo.Type.Entity.RequestType;
import POC.demo.Type.repository.RequestTypeRepository;
import POC.demo.common.Exception.PocException;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class RequestTypeService {

    private final RequestTypeRepository repo;

    public List<RequestTypeResponse> findAll() {
        return repo.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public List<RequestTypeResponse> findRoots() {
        return repo.findByParentIdIsNullOrderByIdAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<RequestTypeResponse> findChildren(Long parentId) {
        getEntity(parentId);

        return repo.findByParentIdOrderByIdAsc(parentId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public RequestTypeResponse get(Long id) {
        return toResponse(getEntity(id));
    }

    public RequestTypeResponse create(RequestTypeRequest req) {

        checkParent(req.parentId());

        RequestType type = new RequestType();

        type.setCode(req.code().trim());
        type.setName(req.name().trim());
        type.setParentId(req.parentId());

        return toResponse(repo.save(type));
    }

    public RequestTypeResponse update(Long id, RequestTypeRequest req) {

        RequestType type = getEntity(id);

        checkParent(req.parentId());
        checkCycle(id, req.parentId());

        type.setCode(req.code().trim());
        type.setName(req.name().trim());
        type.setParentId(req.parentId());

        return toResponse(repo.save(type));
    }

    public void delete(Long id) {

        getEntity(id);

        if (repo.existsByParentId(id)) {
            throw new PocException(
                    HttpStatus.BAD_REQUEST,
                    "REQUEST_TYPE_HAS_CHILDREN",
                    "Cannot delete request type that has children"
            );
        }

        repo.deleteById(id);
    }

    public List<RequestType> lineage(Long id) {

        List<RequestType> result = new ArrayList<>();

        RequestType type = getEntity(id);
        result.add(type);

        while (type.getParentId() != null && result.size() < 20) {
            type = getEntity(type.getParentId());
            result.add(type);
        }

        return result;
    }

    public RequestType root(Long id) {

        List<RequestType> types = lineage(id);

        return types.get(types.size() - 1);
    }

    public RequestType getEntity(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new PocException(
                        HttpStatus.NOT_FOUND,
                        "REQUEST_TYPE_NOT_FOUND",
                        "Request type not found: " + id
                ));
    }

    private void checkParent(Long parentId) {

        if (parentId != null && !repo.existsById(parentId)) {
            throw new PocException(
                    HttpStatus.BAD_REQUEST,
                    "PARENT_NOT_FOUND",
                    "Parent request type not found: " + parentId
            );
        }
    }

    private void checkCycle(Long id, Long parentId) {

        Long currentId = parentId;
        int depth = 0;

        while (currentId != null && depth++ < 20) {

            if (currentId.equals(id)) {
                throw new PocException(
                        HttpStatus.BAD_REQUEST,
                        "REQUEST_TYPE_CYCLE",
                        "Circular parent relationship is not allowed"
                );
            }

            RequestType current = getEntity(currentId);
            currentId = current.getParentId();
        }

        if (currentId != null) {
            throw new PocException(
                    HttpStatus.BAD_REQUEST,
                    "REQUEST_TYPE_DEPTH_EXCEEDED",
                    "Maximum hierarchy depth exceeded"
            );
        }
    }

    private RequestTypeResponse toResponse(RequestType type) {

        return RequestTypeResponse.builder()
                .id(type.getId())
                .code(type.getCode())
                .name(type.getName())
                .parentId(type.getParentId())
                .build();
    }
}
