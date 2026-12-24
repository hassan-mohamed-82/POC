package POC.demo.Request.dto;

import POC.demo.common.Enums.FieldDataType;

import java.util.Map;

public record FieldResponse(Long id, Long requestTypeId, String fieldName, String label,
                            FieldDataType dataType, boolean required, Map<String, Object> derived) {}