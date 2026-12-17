package POC.demo.Type.DTO;

import jakarta.validation.constraints.NotBlank;

public record RequestTypeRequest(

        @NotBlank String code,

        @NotBlank String name,

        Long parentId

) {}