package POC.demo.Request.dto;


import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record CreateRequestDto(
        @NotNull(message = "requestTypeId is required") Long requestTypeId,
        Map<String, Object> fieldValues
) {}