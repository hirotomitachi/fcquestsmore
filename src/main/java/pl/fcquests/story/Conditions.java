package pl.fcquests.story;

import java.util.function.BiFunction;

/**
 * Warunki uzywane w plikach misji, np. "zaginiony_kupiec.cialo_zbadane && !zaginiony_kupiec.lapowka"
 * albo "zaginiony_kupiec.zakonczenie == pelne".
 */
public final class Conditions {
    private Conditions() {
    }

    public static boolean test(String expression, BiFunction<String, String, Object> fact) {
        for (String part : expression.split("&&")) {
            if (!single(part.trim(), fact)) {
                return false;
            }
        }
        return true;
    }

    private static boolean single(String s, BiFunction<String, String, Object> fact) {
        if (s.isEmpty()) {
            return true;
        }
        boolean notEquals = s.contains("!=");
        if (notEquals || s.contains("==")) {
            String[] p = s.split(notEquals ? "!=" : "==", 2);
            String expected = p.length > 1 ? p[1].trim().replace("\"", "") : "";
            boolean eq = String.valueOf(value(p[0].trim(), fact)).equals(expected);
            return notEquals != eq;
        }
        boolean negate = s.startsWith("!");
        Object v = value(negate ? s.substring(1).trim() : s, fact);
        boolean truthy = v instanceof Boolean b ? b
                : v instanceof Number n ? n.doubleValue() != 0
                : v != null && !String.valueOf(v).isEmpty();
        return negate != truthy;
    }

    private static Object value(String ref, BiFunction<String, String, Object> fact) {
        int dot = ref.lastIndexOf('.');
        return dot < 0 ? null : fact.apply(ref.substring(0, dot), ref.substring(dot + 1));
    }
}
