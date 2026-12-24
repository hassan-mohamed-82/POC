package POC.demo.Request.Service;


import POC.demo.Request.Entity.RequestTypeField;
import POC.demo.Request.Repository.RequestTypeFieldRepository;
import POC.demo.Request.dto.CreateFieldDto;
import POC.demo.Request.dto.FieldResponse;
import POC.demo.Type.Entity.RequestType;
import POC.demo.Type.Service.RequestTypeService;          // FIX
import POC.demo.common.Enums.FieldDataType;
import POC.demo.common.Exception.PocException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RequestFieldService {

    private static final Set<String> DERIVED_TYPES = Set.of("DAYS_BETWEEN", "MINUTES_BETWEEN");

    private final RequestTypeFieldRepository repo;
    private final RequestTypeService types;

    // ---- تعريف الحقول (الأدمن) ----

    @Transactional(readOnly = true)
    public List<FieldResponse> list(Long typeId) {
        return fieldsFor(typeId).stream().map(RequestFieldService::toResponse).toList();
    }

    @Transactional
    public FieldResponse create(Long typeId, CreateFieldDto dto) {
        types.get(typeId);
        String name = dto.fieldName();
        if (name.equals("type_code")) {
            throw bad("INVALID_FIELD", "'type_code' is reserved");
        }
        List<RequestTypeField> existing = fieldsFor(typeId);
        if (existing.stream().anyMatch(f -> f.getFieldName().equals(name))) {
            throw new PocException(HttpStatus.CONFLICT, "DUPLICATE_FIELD", "Field already exists on this type: " + name);
        }
        if (dto.derived() != null) {
            checkDerived(dto, existing);
        }
        RequestTypeField f = new RequestTypeField();
        f.setRequestTypeId(typeId);
        f.setFieldName(name);
        f.setLabel(dto.label().trim());
        f.setDataType(dto.dataType());
        f.setRequired(dto.derived() == null && dto.required());
        f.setDerived(dto.derived());
        return toResponse(repo.save(f));
    }

    @Transactional
    public void delete(Long typeId, Long fieldId) {
        RequestTypeField f = repo.findById(fieldId).filter(x -> x.getRequestTypeId().equals(typeId)).orElseThrow(() ->
                new PocException(HttpStatus.NOT_FOUND, "FIELD_NOT_FOUND", "Field not found: " + fieldId));
        repo.delete(f); // لو فيه flow شرطه على الحقل ده، هيطلع 409 وقت التنفيذ
    }

    // ---- استخدام الحقول ----

    /** Fields of the type plus everything inherited from its parents (the child wins on same name). */
    @Transactional(readOnly = true)
    public List<RequestTypeField> fieldsFor(Long typeId) {
        List<RequestType> lineage = types.lineage(typeId); // leaf ... root
        Map<String, RequestTypeField> byName = new LinkedHashMap<>();
        for (int i = lineage.size() - 1; i >= 0; i--) {
            for (RequestTypeField f : repo.findByRequestTypeIdOrderByIdAsc(lineage.get(i).getId())) {
                byName.put(f.getFieldName(), f);
            }
        }
        return new ArrayList<>(byName.values());
    }

    /** Names HR may use in conditions for this type. */
    @Transactional(readOnly = true)
    public Set<String> conditionFields(Long typeId) {
        Set<String> out = new LinkedHashSet<>();
        fieldsFor(typeId).forEach(f -> out.add(f.getFieldName()));
        out.add("type_code");
        return out;
    }

    /** Checks the submitted values against the type's fields and returns the cleaned values to store. */
    @Transactional(readOnly = true)
    public Map<String, Object> validate(Long typeId, Map<String, Object> fieldValues) {
        Map<String, Object> in = fieldValues == null ? Map.of() : fieldValues;
        List<RequestTypeField> fields = fieldsFor(typeId);
        Map<String, RequestTypeField> byName = new HashMap<>();
        fields.forEach(f -> byName.put(f.getFieldName(), f));

        for (String key : in.keySet()) {
            RequestTypeField f = byName.get(key);
            if (f == null) {
                throw bad("UNKNOWN_FIELD", "Unknown field: " + key);
            }
            if (f.getDerived() != null) {
                throw bad("CALCULATED_FIELD", "'" + key + "' is calculated, don't send it");
            }
        }
        Map<String, Object> clean = new LinkedHashMap<>();
        for (RequestTypeField f : fields) {
            if (f.getDerived() != null) {
                continue;
            }
            Object v = in.get(f.getFieldName());
            if (v == null || (v instanceof String s && s.isBlank())) {
                if (f.isRequired()) {
                    throw bad("FIELD_REQUIRED", "'" + f.getFieldName() + "' is required");
                }
                continue;
            }
            checkType(f, v);
            clean.put(f.getFieldName(), v instanceof String s ? s.trim() : v);
        }
        for (RequestTypeField f : fields) {
            if (f.getDerived() != null) {
                Object d = derive(f.getDerived(), clean);
                if (d instanceof Number n && n.longValue() <= 0) {
                    throw bad("INVALID_RANGE", "'" + f.getLabel() + "' must be positive: the end is before the start");
                }
            }
        }
        return clean;
    }

    /** The values conditions are evaluated against: fieldValues + calculated fields + type_code. */
    @Transactional(readOnly = true)
    public Map<String, Object> facts(Long typeId, Map<String, Object> fieldValues) {
        Map<String, Object> facts = new HashMap<>(fieldValues);
        for (RequestTypeField f : fieldsFor(typeId)) {
            if (f.getDerived() != null) {
                Object d = derive(f.getDerived(), fieldValues);
                if (d != null) {
                    facts.put(f.getFieldName(), d);
                }
            }
        }
        facts.put("type_code", types.get(typeId).code());
        return facts;
    }

    // ---- internals ----

    private static void checkDerived(CreateFieldDto dto, List<RequestTypeField> existing) {
        Object type = dto.derived().get("type");
        if (!(type instanceof String t) || !DERIVED_TYPES.contains(t)) {
            throw bad("INVALID_FIELD", "derived.type must be one of " + DERIVED_TYPES);
        }
        FieldDataType expected = t.equals("DAYS_BETWEEN") ? FieldDataType.DATE : FieldDataType.TIME;
        for (String side : List.of("from", "to")) {
            String ref = String.valueOf(dto.derived().get(side));
            boolean ok = existing.stream().anyMatch(f ->
                    f.getFieldName().equals(ref) && f.getDerived() == null && f.getDataType() == expected);
            if (!ok) {
                throw bad("INVALID_FIELD", "derived." + side + " must be an existing " + expected + " field");
            }
        }
        if (dto.dataType() != FieldDataType.NUMBER) {
            throw bad("INVALID_FIELD", "derived fields must be NUMBER");
        }
    }

    private static Object derive(Map<String, Object> spec, Map<String, Object> values) {
        Object from = values.get(String.valueOf(spec.get("from")));
        Object to = values.get(String.valueOf(spec.get("to")));
        if (from == null || to == null) {
            return null;
        }
        return switch (String.valueOf(spec.get("type"))) {
            case "DAYS_BETWEEN" -> ChronoUnit.DAYS.between(LocalDate.parse(from.toString()), LocalDate.parse(to.toString())) + 1;
            case "MINUTES_BETWEEN" -> Duration.between(LocalTime.parse(from.toString()), LocalTime.parse(to.toString())).toMinutes();
            default -> throw new IllegalStateException("Unknown derived type: " + spec.get("type"));
        };
    }

    private static void checkType(RequestTypeField f, Object v) {
        boolean ok;
        try {
            ok = switch (f.getDataType()) {
                case NUMBER -> v instanceof Number;
                case STRING -> v instanceof String;
                case BOOLEAN -> v instanceof Boolean;
                case DATE -> v instanceof String s && LocalDate.parse(s) != null;
                case TIME -> v instanceof String s && LocalTime.parse(s) != null;
            };
        } catch (DateTimeParseException e) {
            ok = false;
        }
        if (!ok) {
            throw bad("INVALID_FIELD_VALUE", "'" + f.getFieldName() + "' must be " + f.getDataType()
                    + (f.getDataType() == FieldDataType.DATE ? " (yyyy-MM-dd)" : f.getDataType() == FieldDataType.TIME ? " (HH:mm)" : ""));
        }
    }

    private static FieldResponse toResponse(RequestTypeField f) {
        return new FieldResponse(f.getId(), f.getRequestTypeId(), f.getFieldName(), f.getLabel(),
                f.getDataType(), f.isRequired(), f.getDerived());
    }

    private static PocException bad(String code, String message) {
        return new PocException(HttpStatus.BAD_REQUEST, code, message);
    }
}