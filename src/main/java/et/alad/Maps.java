package et.alad;

import java.util.List;
import java.util.Map;

/** Small helpers for reading loosely-typed decoded JSON objects. */
final class Maps {

    private Maps() {
    }

    static String str(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v instanceof String s && !s.isEmpty()) {
                return s;
            }
        }
        return null;
    }

    static double num(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v instanceof Number n) {
                return n.doubleValue();
            }
        }
        return 0.0;
    }

    static boolean bool(Map<String, Object> m, String key) {
        return Boolean.TRUE.equals(m.get(key));
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> object(Map<String, Object> m, String... keys) {
        for (String k : keys) {
            Object v = m.get(k);
            if (v instanceof Map<?, ?> obj) {
                return (Map<String, Object>) obj;
            }
        }
        return Map.of();
    }

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> list(Map<String, Object> m, String key) {
        Object v = m.get(key);
        if (v instanceof List<?> l) {
            return (List<Map<String, Object>>) (List<?>) l;
        }
        return List.of();
    }
}
