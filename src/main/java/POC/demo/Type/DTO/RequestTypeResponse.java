package POC.demo.Type.DTO;

import lombok.Builder;

@Builder
public record RequestTypeResponse(
        Long id,
        String code,
        String name,
        Long parentId
) {}