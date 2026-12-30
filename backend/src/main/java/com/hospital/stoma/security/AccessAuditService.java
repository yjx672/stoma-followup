package com.hospital.stoma.security;

import com.hospital.stoma.common.Db;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;

/** 操作日志与 403 越权审计。 */
@Service
public class AccessAuditService {
    private static final Logger log = LoggerFactory.getLogger(AccessAuditService.class);
    private final Db db;

    public AccessAuditService(Db db) {
        this.db = db;
    }

    public void log(String module, String action, String bizType, Long bizId, String resultStatus,
                    String content, Integer costMs) {
        try {
            AuthPrincipal p = SecurityUtils.currentOrNull();
            HttpServletRequest req = currentRequest();
            String method = req == null ? null : req.getMethod();
            String uri = req == null ? null : req.getRequestURI();
            String ip = req == null ? null : clientIp(req);
            db.insert("INSERT INTO sys_oper_log(operator_id, operator_role, dept_id, module, action, biz_type, biz_id, " +
                            "request_method, request_uri, client_ip, result_status, content, cost_ms, create_time, update_time) " +
                            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    p == null ? null : p.getUserId(), p == null ? null : p.getRole(), p == null ? null : p.getDeptId(),
                    module, action, bizType, bizId, method, uri, ip, resultStatus, truncate(content, 1000), costMs,
                    LocalDateTime.now(), LocalDateTime.now());
        } catch (Exception e) {
            log.warn("写入操作日志失败: {}", e.getMessage());
        }
    }

    public void logDenied(String module, String content) {
        log(module, "ACCESS_DENY_403", null, null, "DENIED_403", content, null);
    }

    private HttpServletRequest currentRequest() {
        try {
            var attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            return attrs == null ? null : attrs.getRequest();
        } catch (Exception e) {
            return null;
        }
    }

    private String clientIp(HttpServletRequest req) {
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) return xff.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    private String truncate(String s, int max) {
        if (s == null) return null;
        return s.length() <= max ? s : s.substring(0, max);
    }
}