package com.hospital.stoma.modules.human;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 人工工单截止时间计算器：严格读取已确认的 work_order_rule + work_time_config，不写死任何时效与排班。
 */
@Component
public class WorkTimeCalculator {
    private final Db db;

    public WorkTimeCalculator(Db db) {
        this.db = db;
    }

    public Map<String, Object> requireConfirmedRule(Long deptId) {
        Map<String, Object> rule = db.one("SELECT * FROM work_order_rule WHERE dept_id=? AND deleted=0 AND config_status='CONFIRMED' ORDER BY id DESC LIMIT 1", deptId);
        if (rule == null) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "人工工单响应时效规则待科室负责人确认，无法计算截止时间");
        return rule;
    }

    public List<Map<String, Object>> requireConfirmedWorkTimes(Long deptId) {
        List<Map<String, Object>> rows = db.list("SELECT * FROM work_time_config WHERE dept_id=? AND deleted=0 AND config_status='CONFIRMED' ORDER BY id", deptId);
        if (rows.isEmpty()) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "人工工单工作时间排班配置待科室负责人确认，无法计算截止时间");
        return rows;
    }

    public LocalDateTime calculateDeadline(Long deptId, LocalDateTime start) {
        Map<String, Object> rule = requireConfirmedRule(deptId);
        List<Map<String, Object>> configs = requireConfirmedWorkTimes(deptId);
        int hours = Db.asInt(rule.get("responseLimitHours")) == null ? 0 : Db.asInt(rule.get("responseLimitHours"));
        if (hours <= 0) throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "人工工单响应时限配置无效，请联系科室负责人确认");
        Map<Integer, List<Window>> weekly = new HashMap<>();
        Map<LocalDate, List<Window>> specialWork = new HashMap<>();
        Set<LocalDate> offDates = new HashSet<>();
        for (Map<String, Object> c : configs) {
            String type = c.get("configType") == null ? "" : String.valueOf(c.get("configType")).toUpperCase();
            LocalTime startTime = Db.asTime(c.get("workStartTime"));
            LocalTime endTime = Db.asTime(c.get("workEndTime"));
            LocalDate specialDate = Db.asDate(c.get("specialDate"));
            if (specialDate != null) {
                if (type.contains("OFF") || type.contains("HOLIDAY") || type.contains("REST")) {
                    offDates.add(specialDate);
                } else if (startTime != null && endTime != null && startTime.isBefore(endTime)) {
                    specialWork.computeIfAbsent(specialDate, k -> new ArrayList<>()).add(new Window(startTime, endTime));
                } else {
                    // 调休上班日但未单独给时间：沿用该星期几的常规工作时间（计算时回退）
                    specialWork.computeIfAbsent(specialDate, k -> new ArrayList<>());
                }
            } else if (startTime != null && endTime != null && startTime.isBefore(endTime)) {
                for (int day : parseMask(c.get("weekdayMask"))) {
                    weekly.computeIfAbsent(day, k -> new ArrayList<>()).add(new Window(startTime, endTime));
                }
            }
        }
        if (weekly.isEmpty() && specialWork.isEmpty()) {
            throw new BizException(ErrorCode.TEMPLATE_CONFIG_PENDING, "人工工单工作时间排班配置不完整，请联系科室负责人确认");
        }
        for (List<Window> list : weekly.values()) list.sort((a, b) -> a.start.compareTo(b.start));
        LocalDateTime cursor = start == null ? LocalDateTime.now() : start;
        long remainingSeconds = hours * 3600L;
        int guard = 0;
        while (remainingSeconds > 0 && guard++ < 4000) {
            LocalDate date = cursor.toLocalDate();
            List<Window> windows = windowsFor(date, weekly, specialWork, offDates);
            if (windows != null && !windows.isEmpty()) {
                for (Window w : windows) {
                    LocalDateTime ws = LocalDateTime.of(date, w.start);
                    LocalDateTime we = LocalDateTime.of(date, w.end);
                    LocalDateTime effStart = cursor.isAfter(ws) ? cursor : ws;
                    if (effStart.isBefore(we)) {
                        long avail = Duration.between(effStart, we).getSeconds();
                        if (remainingSeconds <= avail) {
                            return effStart.plusSeconds(remainingSeconds);
                        }
                        remainingSeconds -= avail;
                        cursor = we;
                    }
                }
            }
            cursor = date.plusDays(1).atStartOfDay();
        }
        throw BizException.badRequest("无法计算工单截止时间，请检查排班配置");
    }

    private List<Window> windowsFor(LocalDate date, Map<Integer, List<Window>> weekly,
                                    Map<LocalDate, List<Window>> specialWork, Set<LocalDate> offDates) {
        if (offDates.contains(date)) return List.of();
        if (specialWork.containsKey(date)) {
            List<Window> explicit = specialWork.get(date);
            if (explicit != null && !explicit.isEmpty()) {
                List<Window> sorted = new ArrayList<>(explicit);
                sorted.sort((a, b) -> a.start.compareTo(b.start));
                return sorted;
            }
            // 调休上班日：沿用该日期的星期常规班次
            List<Window> fallback = weekly.get(date.getDayOfWeek().getValue());
            return fallback == null ? List.of() : fallback;
        }
        List<Window> list = weekly.get(date.getDayOfWeek().getValue());
        return list == null ? List.of() : list;
    }

    private Set<Integer> parseMask(Object mask) {
        Set<Integer> days = new HashSet<>();
        if (mask == null) return days;
        String s = String.valueOf(mask).trim();
        if (s.isEmpty()) return days;
        for (String part : s.split(",")) {
            part = part.trim();
            if (part.isEmpty()) continue;
            if (part.contains("-")) {
                String[] seg = part.split("-", 2);
                try {
                    int a = Integer.parseInt(seg[0].trim()), b = Integer.parseInt(seg[1].trim());
                    for (int d = Math.min(a, b); d <= Math.max(a, b); d++) if (d >= 1 && d <= 7) days.add(d);
                } catch (Exception ignored) {
                }
            } else {
                try {
                    int d = Integer.parseInt(part);
                    if (d >= 1 && d <= 7) days.add(d);
                } catch (Exception ignored) {
                }
            }
        }
        return days;
    }

    private record Window(LocalTime start, LocalTime end) {
    }
}