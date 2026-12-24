package POC.demo.Request.dto;


import POC.demo.common.Enums.FieldDataType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record CreateFieldDto(
        @NotBlank
        @Pattern(regexp = "[a-z][a-z0-9_]{0,49}",
                message = "fieldName must be lowercase letters, digits or underscore, starting with a letter")
        String fieldName,

        @NotBlank @Size(max = 100) String label,

        @NotNull(message = "dataType is required") FieldDataType dataType,

        boolean required,

        Map<String, Object> derived   // اختياري، للحقل المحسوب
) {}