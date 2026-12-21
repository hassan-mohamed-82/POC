package POC.demo.Workflow.Controller;


import POC.demo.Workflow.DTO.WorkflowDto;
import POC.demo.Workflow.Service.WorkflowAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/workflows")
@RequiredArgsConstructor
public class WorkflowAdminController {

    private final WorkflowAdminService service;

    @GetMapping("/{requestTypeId}")
    public WorkflowDto get(@PathVariable Long requestTypeId) {
        return service.get(requestTypeId);
    }

    @PutMapping("/{requestTypeId}")
    public WorkflowDto replace(@PathVariable Long requestTypeId, @RequestBody WorkflowDto dto) {
        return service.replace(requestTypeId, dto);
    }

    @DeleteMapping("/{requestTypeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long requestTypeId) {
        service.delete(requestTypeId);
    }
}