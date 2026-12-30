package com.hospital.stoma.common;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 请求参数与响应 Map 的便捷构造工具。 */
public final class Req {
    private Req() {
    }

    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), kv[i + 1]);
        }
        return m;
    }

    public static String str(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        if (v == null) return null;
        String s = String.valueOf(v).trim();
        return s.isEmpty() ? null : s;
    }

    public static String strReq(Map<String, Object> body, String key, String label) {
        String s = str(body, key);
        if (s == null) throw BizException.badRequest(label + "不能为空");
        return s;
    }

    public static Long longVal(Map<String, Object> body, String key) {
        return body == null ? null : Db.asLong(body.get(key));
    }

    public static Long longReq(Map<String, Object> body, String key, String label) {
        Long v = longVal(body, key);
        if (v == null) throw BizException.badRequest(label + "不能为空");
        return v;
    }

    public static Integer intVal(Map<String, Object> body, String key, Integer def) {
        Integer v = body == null ? null : Db.asInt(body.get(key));
        return v == null ? def : v;
    }

    public static Boolean boolVal(Map<String, Object> body, String key, Boolean def) {
        Object v = body == null ? null : body.get(key);
        if (v == null) return def;
        if (v instanceof Boolean b) return b;
        String s = String.valueOf(v).trim();
        return "1".equals(s) || "true".equalsIgnoreCase(s) || "yes".equalsIgnoreCase(s);
    }

    public static LocalDate date(Map<String, Object> body, String key) {
        return body == null ? null : Db.asDate(body.get(key));
    }

    public static LocalDateTime dateTime(Map<String, Object> body, String key) {
        return body == null ? null : Db.asDateTime(body.get(key));
    }

    @SuppressWarnings("unchecked")
    public static List<Map<String, Object>> maps(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        return Db.castList(v);
    }

    @SuppressWarnings("unchecked")
    public static List<Object> list(Map<String, Object> body, String key) {
        Object v = body == null ? null : body.get(key);
        if (v instanceof List<?> l) return new ArrayList<>(l);
        return new ArrayList<>();
    }

    public static int pageNum(Map<String, Object> body) {
        Integer n = intVal(body, "pageNum", 1);
        return n == null || n < 1 ? 1 : n;
    }

    public static int pageSize(Map<String, Object> body) {
        Integer n = intVal(body, "pageSize", 10);
        return n == null || n < 1 ? 10 : Math.min(n, 100);
    }

    public static String like(String keyword) {
        return keyword == null ? null : "%" + keyword.trim() + "%";
    }
}