package POC.demo.Excuse.Controller;


import POC.demo.Excuse.Entity.ExcuseRequest;
import POC.demo.Excuse.Service.ExcuseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/excuses")
@RequiredArgsConstructor
public class ExcuseController {

    private final ExcuseService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExcuseRequest submit(@RequestHeader("X-Employee-Id") Long empId,
                                @Valid @RequestBody ExcuseService.Create req) {
        return service.submit(empId, req);
    }

    @GetMapping("/my")
    public List<ExcuseRequest> mine(@RequestHeader("X-Employee-Id") Long empId) {
        return service.mine(empId);
    }

    @PostMapping("/{id}/cancel")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@RequestHeader("X-Employee-Id") Long empId,
                       @PathVariable Long id,
                       @RequestParam(required = false) String reason) {
        service.cancel(empId, id, reason);
    }
}