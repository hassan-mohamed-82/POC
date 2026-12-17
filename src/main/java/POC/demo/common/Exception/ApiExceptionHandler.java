package POC.demo.common.Exception;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(PocException.class)
    public ResponseEntity<Map<String, String>> handle(PocException e) {
        return ResponseEntity.status(e.getStatus()).body(Map.of("code", e.getCode(), "message", e.getMessage()));
    }

    // شرط مكتوب غلط
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badInput(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("code", "BAD_REQUEST", "message", String.valueOf(e.getMessage())));
    }

    // شرط على حقل مش موجود (اتعدل في الداتابيز مثلاً)
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> misconfigured(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("code", "WORKFLOW_MISCONFIGURED", "message", String.valueOf(e.getMessage())));
    }
}