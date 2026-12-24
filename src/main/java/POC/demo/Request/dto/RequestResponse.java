package POC.demo.Request.dto;


import POC.demo.common.Enums.RequestStatus;

import java.time.Instant;
import java.util.Map;

public record RequestResponse(
        Long id,
        Long requestTypeId,
        String requestTypeName,
        Long requesterId,
        Map<String, Object> fieldValues,
        RequestStatus status,
        Instant createdAt,
        Instant completedAt
) {}