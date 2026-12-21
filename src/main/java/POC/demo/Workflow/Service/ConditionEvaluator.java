package POC.demo.Workflow.Service;


import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Evaluates the JSON condition stored on a workflow step.
 * <pre>
 * {"all":[ {"field":"days","op":"GT","value":3}, {"any":[ ... ]} ]}
 * </pre>
 * null / empty condition = always true. Operators: EQ NE GT GTE LT LTE IN NOT_IN.
 */
public final class ConditionEvaluator {

    public enum Op { EQ, NE, GT, GTE, LT, LTE, IN, NOT_IN }

    private ConditionEvaluator() {}

    public static boolean matches(Map<String, Object> cond, Map<String, Object> facts) {
        if (cond == null || cond.isEmpty()) {
            return true;
        }
        if (cond.containsKey("all")) {
            for (Object child : list(cond.get("all"))) {
                if (!matches(map(child), facts)) {
                    return false;
                }
            }
            return true;
        }
        if (cond.containsKey("any")) {
            for (Object child : list(cond.get("any"))) {
                if (matches(map(child), facts)) {
                    return true;
                }
            }
            return false;
        }
        return leaf(cond, facts);
    }

    /** Validates the structure and returns every field name used (throws IllegalArgumentException if malformed). */
    public static Set<String> fieldsOf(Map<String, Object> cond) {
        Set<String> out = new LinkedHashSet<>();
        if (cond != null && !cond.isEmpty()) {
            collect(cond, out);
        }
        return out;
    }

    private static void collect(Map<String, Object> node, Set<String> out) {
        boolean all = node.containsKey("all");
        boolean any = node.containsKey("any");
        boolean leaf = node.containsKey("field");
        if ((all ? 1 : 0) + (any ? 1 : 0) + (leaf ? 1 : 0) != 1) {
            throw new IllegalArgumentException("Condition node must have exactly one of: all, any, field -> " + node);
        }
        if (all || any) {
            List<?> children = list(node.get(all ? "all" : "any"));
            if (children.isEmpty()) {
                throw new IllegalArgumentException("'all'/'any' must not be empty");
            }
            for (Object child : children) {
                collect(map(child), out);
            }
            return;
        }
        Object field = node.get("field");
        if (!(field instanceof String name) || name.isBlank()) {
            throw new IllegalArgumentException("'field' must be a non-blank string -> " + node);
        }
        Op op = op(node);
        Object value = node.get("value");
        if (value == null) {
            throw new IllegalArgumentException("'value' is required -> " + node);
        }
        if (op == Op.IN || op == Op.NOT_IN) {
            if (!(value instanceof List<?>)) {
                throw new IllegalArgumentException("IN / NOT_IN need a list value -> " + node);
            }
        } else if ((op == Op.GT || op == Op.GTE || op == Op.LT || op == Op.LTE) && !(value instanceof Number)) {
            throw new IllegalArgumentException("GT/GTE/LT/LTE need a numeric value -> " + node);
        }
        out.add(name);
    }

    private static boolean leaf(Map<String, Object> node, Map<String, Object> facts) {
        String field = String.valueOf(node.get("field"));
        if (!facts.containsKey(field)) {
            throw new IllegalStateException("Unknown condition field: " + field);
        }
        Object actual = facts.get(field);
        Object expected = node.get("value");
        return switch (op(node)) {
            case EQ -> eq(actual, expected);
            case NE -> !eq(actual, expected);
            case GT -> cmp(actual, expected) > 0;
            case GTE -> cmp(actual, expected) >= 0;
            case LT -> cmp(actual, expected) < 0;
            case LTE -> cmp(actual, expected) <= 0;
            case IN -> list(expected).stream().anyMatch(e -> eq(actual, e));
            case NOT_IN -> list(expected).stream().noneMatch(e -> eq(actual, e));
        };
    }

    private static Op op(Map<String, Object> node) {
        try {
            return Op.valueOf(String.valueOf(node.get("op")).toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid or missing 'op' (EQ NE GT GTE LT LTE IN NOT_IN) -> " + node);
        }
    }

    private static boolean eq(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return num(x).compareTo(num(y)) == 0;
        }
        return String.valueOf(a).equalsIgnoreCase(String.valueOf(b));
    }

    private static int cmp(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) {
            return num(x).compareTo(num(y));
        }
        throw new IllegalArgumentException("Cannot compare non-numeric values: " + a + " vs " + b);
    }

    private static BigDecimal num(Number n) {
        return new BigDecimal(n.toString());
    }

    private static List<?> list(Object o) {
        if (o instanceof List<?> l) {
            return l;
        }
        throw new IllegalArgumentException("Expected a list but got: " + o);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object o) {
        if (o instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        throw new IllegalArgumentException("Expected an object but got: " + o);
    }
}