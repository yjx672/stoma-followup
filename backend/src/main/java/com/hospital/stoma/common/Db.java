package com.hospital.stoma.common;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Clob;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 轻量 JDBC 查询助手：统一 snake_case -> camelCase 映射，兼容 MySQL 8 与 H2 MySQL 模式。
 */
@Repository
public class Db {
    private final JdbcTemplate jdbc;

    public Db(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public JdbcTemplate jdbc() {
        return jdbc;
    }

    public List<Map<String, Object>> list(String sql, Object... args) {
        return jdbc.query(sql, (rs, rowNum) -> mapRow(rs), args);
    }

    public Map<String, Object> one(String sql, Object... args) {
        List<Map<String, Object>> rows = list(sql, args);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public int update(String sql, Object... args) {
        return jdbc.update(sql, args);
    }

    public long insert(String sql, Object... args) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            for (int i = 0; i < args.length; i++) {
                ps.setObject(i + 1, args[i]);
            }
            return ps;
        }, holder);
        Number key = null;
        try {
            key = holder.getKey();
        } catch (Exception ignored) {
            // H2 在 RETURN_GENERATED_KEYS 时会同时返回 id/create_time/update_time，需按列名取 id
        }
        if (key == null) {
            Map<String, Object> keys = holder.getKeys();
            if (keys != null && !keys.isEmpty()) {
                Object v = keys.get("id");
                if (v == null) v = keys.get("ID");
                if (v == null) v = keys.values().iterator().next();
                if (v instanceof Number n) key = n;
                else if (v != null) key = Long.valueOf(String.valueOf(v));
            }
        }
        return key == null ? 0L : key.longValue();
    }

    public long count(String sql, Object... args) {
        Number n = jdbc.queryForObject(sql, Number.class, args);
        return n == null ? 0L : n.longValue();
    }

    public String str(String sql, Object... args) {
        List<Map<String, Object>> rows = list(sql, args);
        if (rows.isEmpty()) return null;
        Object v = rows.get(0).values().iterator().next();
        return v == null ? null : String.valueOf(v);
    }

    private Map<String, Object> mapRow(ResultSet rs) throws java.sql.SQLException {
        ResultSetMetaData md = rs.getMetaData();
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= md.getColumnCount(); i++) {
            String label = md.getColumnLabel(i);
            if (label == null || label.isBlank()) label = md.getColumnName(i);
            String key = camel(label.toLowerCase(Locale.ROOT));
            row.put(key, normalize(rs.getObject(i)));
        }
        return row;
    }

    private Object normalize(Object v) throws java.sql.SQLException {
        if (v instanceof Timestamp ts) return ts.toLocalDateTime();
        if (v instanceof java.sql.Date d) return d.toLocalDate();
        if (v instanceof java.sql.Time t) return t.toLocalTime();
        if (v instanceof Clob clob) {
            long len = clob.length();
            return len == 0 ? "" : clob.getSubString(1, (int) len);
        }
        return v;
    }

    public static String camel(String s) {
        if (s == null || !s.contains("_")) return s;
        StringBuilder sb = new StringBuilder();
        boolean upper = false;
        for (char c : s.toCharArray()) {
            if (c == '_') {
                upper = true;
            } else if (upper) {
                sb.append(Character.toUpperCase(c));
                upper = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    // ---- 通用类型转换 ----
    public static Long asLong(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.longValue();
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : Long.valueOf(s);
    }

    public static Integer asInt(Object o) {
        if (o == null) return null;
        if (o instanceof Number n) return n.intValue();
        if (o instanceof Boolean b) return b ? 1 : 0;
        String s = String.valueOf(o).trim();
        return s.isEmpty() ? null : Integer.valueOf(s);
    }

    public static String asStr(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDateTime t) return t.toString();
        if (o instanceof LocalDate d) return d.toString();
        if (o instanceof LocalTime t) return t.toString();
        return String.valueOf(o);
    }

    public static LocalDate asDate(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDate d) return d;
        if (o instanceof java.sql.Date d) return d.toLocalDate();
        if (o instanceof LocalDateTime t) return t.toLocalDate();
        String s = String.valueOf(o).trim();
        if (s.isEmpty()) return null;
        return LocalDate.parse(s.length() > 10 ? s.substring(0, 10) : s);
    }

    public static LocalTime asTime(Object o) {
        if (o == null) return null;
        if (o instanceof LocalTime t) return t;
        if (o instanceof java.sql.Time t) return t.toLocalTime();
        String s = String.valueOf(o).trim();
        if (s.isEmpty()) return null;
        if (s.length() == 5) s = s + ":00";
        if (s.length() > 8) s = s.substring(0, 8);
        return LocalTime.parse(s);
    }

    public static LocalDateTime asDateTime(Object o) {
        if (o == null) return null;
        if (o instanceof LocalDateTime t) return t;
        if (o instanceof Timestamp ts) return ts.toLocalDateTime();
        String s = String.valueOf(o).trim().replace('T', ' ');
        if (s.isEmpty()) return null;
        if (s.length() == 10) return LocalDate.parse(s).atStartOfDay();
        if (s.length() == 16) s = s + ":00";
        if (s.length() > 19) s = s.substring(0, 19);
        return LocalDateTime.parse(s.replace(' ', 'T'));
    }

    public static List<Map<String, Object>> castList(Object o) {
        List<Map<String, Object>> out = new ArrayList<>();
        if (o instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof Map<?, ?> m) {
                    Map<String, Object> copy = new LinkedHashMap<>();
                    m.forEach((k, v) -> copy.put(String.valueOf(k), v));
                    out.add(copy);
                }
            }
        }
        return out;
    }
}