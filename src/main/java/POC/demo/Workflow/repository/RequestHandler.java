package POC.demo.Workflow.repository;


import java.util.Map;
import java.util.Set;

/** Each request module (LEAVE, EXCUSE, ...) implements this so the engine stays generic. */
public interface RequestHandler {

    String kind();

    /** Field names HR is allowed to use inside conditions for this kind. */
    Set<String> conditionFields();

    /** Values the conditions are evaluated against, e.g. {days=4, type_code="UNPAID"}. */
    Map<String, Object> conditionFacts(Long requestId);

    void onApproved(Long requestId);

    void onRejected(Long requestId);

    void onCancelled(Long requestId);
}