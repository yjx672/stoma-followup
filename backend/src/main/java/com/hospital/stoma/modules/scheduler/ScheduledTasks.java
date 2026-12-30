package com.hospital.stoma.modules.scheduler;

import com.hospital.stoma.common.Db;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 定时任务：每日 T-1/T0 提醒、逾期未访标记、每小时 24h 未读重提、每 15 分钟工单超时标红、每日清理。全部幂等可重入。 */
@Component
public class ScheduledTasks {
    private static final Logger log = LoggerFactory.getLogger(ScheduledTasks.class);
    private final Db db;

    public ScheduledTasks(Db db) {
        this.db = db;
    }

    /** 每日 08:00：T-1/T0 随访计划提醒（同一计划每日仅提醒一次）。 */
    @Scheduled(cron = "0 0 8 * * ?", zone = "Asia/Shanghai")
    public void dailyFollowupReminders() {
        int count = remindDuePlans(LocalDate.now());
        log.info("定时任务 dailyFollowupReminders 完成，发送提醒 {} 条", count);
    }

    public int remindDuePlans(LocalDate today) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dayStart = today.atStartOfDay();
        List<Map<String, Object>> plans = db.list("SELECT pl.id, pl.patient_id, pl.timepoint_name, pl.plan_date, p.user_id, p.patient_name " +
                "FROM followup_plan pl JOIN patient_profile p ON p.id=pl.patient_id WHERE pl.deleted=0 AND pl.plan_status='PENDING' " +
                "AND pl.plan_date IN (?, ?)", today, today.plusDays(1));
        int sent = 0;
        for (Map<String, Object> pl : plans) {
            Long userId = Db.asLong(pl.get("userId"));
            if (userId == null) continue;
            long exists = db.count("SELECT COUNT(*) FROM sys_message WHERE receiver_id=? AND msg_type='FOLLOW_REMIND' AND biz_type='FOLLOWUP_PLAN' " +
                    "AND biz_id=? AND create_time>=? AND deleted=0", userId, pl.get("id"), dayStart);
            if (exists > 0) continue;
            LocalDate planDate = Db.asDate(pl.get("planDate"));
            boolean todayFlag = planDate.equals(today);
            String title = todayFlag ? "今日随访提醒" : "明日随访提醒";
            String content = "您的「" + pl.get("timepointName") + "」随访计划安排在 " + planDate + (todayFlag ? "（今天）" : "（明天）")
                    + "，请按时点击填写随访问卷；如已线下完成，请联系主管医护代录。";
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                            "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    userId, "FOLLOW_REMIND", title, content, "FOLLOWUP_PLAN", pl.get("id"), 0, 1, now, now, now);
            sent++;
        }
        return sent;
    }

    /** 每日 08:05：超过延迟容忍天数仍未访的计划置为 OVERDUE_UNVISITED。 */
    @Scheduled(cron = "0 5 8 * * ?", zone = "Asia/Shanghai")
    public void markOverdueUnvisited() {
        int count = markOverdueUnvisited(LocalDate.now());
        log.info("定时任务 markOverdueUnvisited 完成，标记逾期未访 {} 条", count);
    }

    public int markOverdueUnvisited(LocalDate today) {
        List<Map<String, Object>> plans = db.list("SELECT pl.id, pl.patient_id, pl.plan_date, pl.timepoint_name, i.overdue_grace_days, p.user_id " +
                "FROM followup_plan pl JOIN followup_template_item i ON i.id=pl.template_item_id " +
                "JOIN patient_profile p ON p.id=pl.patient_id WHERE pl.deleted=0 AND pl.plan_status='PENDING'");
        LocalDateTime now = LocalDateTime.now();
        int marked = 0;
        for (Map<String, Object> pl : plans) {
            LocalDate planDate = Db.asDate(pl.get("planDate"));
            int grace = Db.asInt(pl.get("overdueGraceDays")) == null ? 0 : Db.asInt(pl.get("overdueGraceDays"));
            if (planDate != null && planDate.plusDays(grace).isBefore(today)) {
                int updated = db.update("UPDATE followup_plan SET plan_status='OVERDUE_UNVISITED', timeliness_status='OVERDUE', update_time=? " +
                        "WHERE id=? AND plan_status='PENDING'", now, pl.get("id"));
                if (updated > 0) {
                    marked++;
                    Long userId = Db.asLong(pl.get("userId"));
                    if (userId != null) {
                        db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                                        "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                                userId, "FOLLOW_OVERDUE", "随访计划已逾期",
                                "您的「" + pl.get("timepoint_name") + "」随访计划（" + planDate + "）已超过延迟容忍期，请尽快联系主管医护进行补录或调整。",
                                "FOLLOWUP_PLAN", pl.get("id"), 0, 1, now, now, now);
                    }
                }
            }
        }
        return marked;
    }

    /** 每小时：24 小时未读消息重发 1 次（remind_count 1->2，之后不再重发）。 */
    @Scheduled(cron = "0 0 * * * ?", zone = "Asia/Shanghai")
    public void resendUnreadMessages() {
        int count = resendUnreadMessages(LocalDateTime.now());
        log.info("定时任务 resendUnreadMessages 完成，重提 {} 条", count);
    }

    public int resendUnreadMessages(LocalDateTime now) {
        LocalDateTime threshold = now.minusHours(24);
        List<Map<String, Object>> rows = db.list("SELECT * FROM sys_message WHERE deleted=0 AND is_read=0 AND remind_count=1 AND last_remind_at<=? " +
                "ORDER BY id LIMIT 500", threshold);
        int count = 0;
        for (Map<String, Object> m : rows) {
            int updated = db.update("UPDATE sys_message SET remind_count=2, last_remind_at=?, update_time=? WHERE id=? AND is_read=0 AND remind_count=1",
                    now, now, m.get("id"));
            if (updated == 0) continue;
            db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, " +
                            "create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    m.get("receiverId"), m.get("msgType"), "【再次提醒】" + m.get("title"), m.get("content"),
                    m.get("bizType"), m.get("bizId"), 0, 2, now, now, now);
            count++;
        }
        return count;
    }

    /** 每 15 分钟：扫描未完结工单是否超过响应截止时间并置 is_overdue=1。 */
    @Scheduled(cron = "0 */15 * * * ?", zone = "Asia/Shanghai")
    public void scanOverdueTickets() {
        int count = scanOverdueTickets(LocalDateTime.now());
        log.info("定时任务 scanOverdueTickets 完成，标记超时工单 {} 条", count);
    }

    public int scanOverdueTickets(LocalDateTime now) {
        return db.update("UPDATE consult_ticket SET is_overdue=1, update_time=? WHERE deleted=0 AND is_overdue=0 " +
                "AND status IN ('PENDING','CLAIMED') AND deadline_at < ?", now, now);
    }

    /** 每日 03:00：清理过期随访草稿并标记过期绑定码。 */
    @Scheduled(cron = "0 0 3 * * ?", zone = "Asia/Shanghai")
    public void cleanupExpired() {
        Map<String, Integer> res = cleanupExpired(LocalDateTime.now());
        log.info("定时任务 cleanupExpired 完成：{}", res);
    }

    public Map<String, Integer> cleanupExpired(LocalDateTime now) {
        int drafts = db.update("UPDATE followup_draft SET deleted=1, update_time=? WHERE deleted=0 AND expire_at < ?", now, now);
        int codes = db.update("UPDATE patient_bind_code SET status='EXPIRED', update_time=? WHERE deleted=0 AND status IN ('ACTIVE','LOCKED') AND expire_at < ?", now, now);
        Map<String, Integer> res = new LinkedHashMap<>();
        res.put("expiredDrafts", drafts);
        res.put("expiredBindCodes", codes);
        return res;
    }
}