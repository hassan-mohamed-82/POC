
package POC.demo.Excuse.Service;

import POC.demo.Excuse.Entity.ExcuseRequest;
import POC.demo.Excuse.repository.ExcuseRequestRepository;
import POC.demo.Type.Service.RequestTypeService;
import POC.demo.Workflow.repository.RequestHandler;
import POC.demo.common.Enums.RequestStatus;
import POC.demo.common.Exception.PocException;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ExcuseApprovalHandler implements RequestHandler {

    private final ExcuseRequestRepository repo;
    private final RequestTypeService types;

    @Override
    public String kind() {
        return ExcuseService.KIND;
    }

    @Override
    public Set<String> conditionFields() {
        return Set.of("minutes", "type_code");
    }

    @Override
    public Map<String, Object> conditionFacts(Long requestId) {
        ExcuseRequest r = get(requestId);

        return Map.of(
                "minutes",
                Duration.between(
                        r.getFromTime(),
                        r.getToTime()
                ).toMinutes(),

                "type_code",
                types.get(r.getRequestTypeId()).code()
        );
    }

    @Override
    public void onApproved(Long requestId) {
        complete(requestId, RequestStatus.APPROVED);
    }

    @Override
    public void onRejected(Long requestId) {
        complete(requestId, RequestStatus.REJECTED);
    }

    @Override
    public void onCancelled(Long requestId) {
        complete(requestId, RequestStatus.CANCELLED);
    }

    private void complete(Long id, RequestStatus status) {
        ExcuseRequest r = get(id);

        r.setStatus(status);
        r.setCompletedAt(Instant.now());

        repo.save(r);
    }

    private ExcuseRequest get(Long id) {
        return repo.findById(id).orElseThrow(() ->
                new PocException(
                        HttpStatus.NOT_FOUND,
                        "EXCUSE_NOT_FOUND",
                        "Excuse request not found: " + id
                ));
    }
}
