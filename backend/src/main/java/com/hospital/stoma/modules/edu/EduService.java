package com.hospital.stoma.modules.edu;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EduService {
    private final Db db;
    private final DataScopeService scope;
    private final AccessAuditService audit;

    public EduService(Db db, DataScopeService scope, AccessAuditService audit) {
        this.db = db;
        this.scope = scope;
        this.audit = audit;
    }

    public PageResult<Map<String, Object>> listArticles(Map<String, Object> query) {
        scope.requireStaff();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE a.deleted=0 AND a.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        String status = Req.str(query, "publishStatus");
        if (status != null) { where.append(" AND a.publish_status=?"); args.add(status); }
        String category = Req.str(query, "categoryCode");
        if (category != null) { where.append(" AND a.category_code=?"); args.add(category); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { where.append(" AND (a.title LIKE ? OR a.summary LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        long total = db.count("SELECT COUNT(*) FROM edu_article a" + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT a.*, u.display_name AS published_by_name FROM edu_article a LEFT JOIN sys_user u ON u.id=a.published_by" +
                where + " ORDER BY a.publish_status ASC, a.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> getArticle(Long id) {
        scope.requireStaff();
        Map<String, Object> a = db.one("SELECT a.*, u.display_name AS published_by_name FROM edu_article a LEFT JOIN sys_user u ON u.id=a.published_by WHERE a.id=? AND a.deleted=0", id);
        if (a == null) throw BizException.notFound("宣教文章不存在");
        if (!Db.asLong(a.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权访问其他科室宣教文章");
        return a;
    }

    @Transactional
    public Map<String, Object> createArticle(Map<String, Object> body) {
        scope.requireStaff();
        LocalDateTime now = LocalDateTime.now();
        long id = db.insert("INSERT INTO edu_article(dept_id, category_code, title, cover_file_id, summary, content_html, publish_status, create_time, update_time, create_by) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?)",
                scope.deptId(), Req.strReq(body, "categoryCode", "宣教分类"), Req.strReq(body, "title", "标题"), Req.longVal(body, "coverFileId"),
                Req.str(body, "summary"), Req.strReq(body, "contentHtml", "正文内容"), "DRAFT", now, now, scope.current().getUserId());
        audit.log("EDU", "EDU_CREATE", "EDU_ARTICLE", id, "SUCCESS", "新建宣教文章", null);
        return getArticle(id);
    }

    @Transactional
    public Map<String, Object> updateArticle(Long id, Map<String, Object> body) {
        scope.requireStaff();
        Map<String, Object> a = db.one("SELECT * FROM edu_article WHERE id=? AND deleted=0", id);
        if (a == null) throw BizException.notFound("宣教文章不存在");
        if (!Db.asLong(a.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权修改其他科室宣教文章");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE edu_article SET category_code=?, title=?, cover_file_id=?, summary=?, content_html=?, publish_status='DRAFT', published_by=NULL, " +
                        "published_at=NULL, update_time=?, update_by=? WHERE id=?",
                Req.str(body, "categoryCode") == null ? a.get("categoryCode") : Req.str(body, "categoryCode"),
                Req.str(body, "title") == null ? a.get("title") : Req.str(body, "title"),
                body.containsKey("coverFileId") ? Req.longVal(body, "coverFileId") : a.get("coverFileId"),
                body.containsKey("summary") ? Req.str(body, "summary") : a.get("summary"),
                Req.str(body, "contentHtml") == null ? a.get("contentHtml") : Req.str(body, "contentHtml"),
                now, scope.current().getUserId(), id);
        audit.log("EDU", "EDU_UPDATE", "EDU_ARTICLE", id, "SUCCESS", "修改宣教文章，状态回到草稿", null);
        return getArticle(id);
    }

    @Transactional
    public Map<String, Object> publish(Long id, Map<String, Object> body) {
        scope.requireAdmin();
        Map<String, Object> a = db.one("SELECT * FROM edu_article WHERE id=? AND deleted=0", id);
        if (a == null) throw BizException.notFound("宣教文章不存在");
        if (!Db.asLong(a.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权发布其他科室宣教文章");
        String status = Req.str(body, "publishStatus");
        if (status == null) status = Req.boolVal(body, "publish", true) ? "PUBLISHED" : "OFFLINE";
        if (!List.of("PUBLISHED", "OFFLINE", "DRAFT").contains(status)) throw BizException.badRequest("发布状态仅支持 PUBLISHED/OFFLINE/DRAFT");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE edu_article SET publish_status=?, published_by=?, published_at=?, update_time=?, update_by=? WHERE id=?",
                status, "PUBLISHED".equals(status) ? scope.current().getUserId() : a.get("publishedBy"),
                "PUBLISHED".equals(status) ? now : a.get("publishedAt"), now, scope.current().getUserId(), id);
        audit.log("EDU", "EDU_PUBLISH", "EDU_ARTICLE", id, "SUCCESS", "宣教文章状态变更为 " + status, null);
        return getArticle(id);
    }

    @Transactional
    public Map<String, Object> push(Map<String, Object> body) {
        scope.requireStaff();
        Long articleId = Req.longReq(body, "articleId", "宣教文章");
        Map<String, Object> article = db.one("SELECT * FROM edu_article WHERE id=? AND deleted=0", articleId);
        if (article == null) throw BizException.notFound("宣教文章不存在");
        if (!Db.asLong(article.get("deptId")).equals(scope.deptId())) throw new org.springframework.security.access.AccessDeniedException("无权推送其他科室宣教文章");
        if (!"PUBLISHED".equals(article.get("publishStatus"))) throw BizException.conflict("仅已发布宣教文章可推送");
        List<Object> rawIds = Req.list(body, "patientIds");
        Long single = Req.longVal(body, "patientId");
        if (rawIds.isEmpty() && single != null) rawIds.add(single);
        if (rawIds.isEmpty()) throw BizException.badRequest("请选择要推送的患者");
        LocalDateTime now = LocalDateTime.now();
        int pushed = 0;
        List<Long> logIds = new ArrayList<>();
        for (Object raw : rawIds) {
            Long patientId = Db.asLong(raw);
            if (patientId == null) continue;
            Map<String, Object> patient = scope.patientForStaff(patientId);
            long logId = db.insert("INSERT INTO edu_push_log(article_id, patient_id, pushed_by, push_channel, is_read, create_time, update_time, create_by) VALUES (?,?,?,?,?,?,?,?)",
                    articleId, patientId, scope.current().getUserId(), "IN_APP", 0, now, now, scope.current().getUserId());
            logIds.add(logId);
            Long userId = Db.asLong(patient.get("userId"));
            if (userId != null) {
                db.insert("INSERT INTO sys_message(receiver_id, msg_type, title, content, biz_type, biz_id, is_read, remind_count, last_remind_at, create_time, update_time) " +
                                "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                        userId, "EDU_PUSH", "健康宣教：" + article.get("title"),
                        article.get("summary") == null ? "医护为您推送了一篇健康宣教文章，请及时查看。" : String.valueOf(article.get("summary")),
                        "EDU_ARTICLE", articleId, 0, 1, now, now, now);
            }
            pushed++;
        }
        audit.log("EDU", "EDU_PUSH", "EDU_ARTICLE", articleId, "SUCCESS", "向 " + pushed + " 位患者推送宣教文章", null);
        return Req.map("articleId", articleId, "pushedCount", pushed, "logIds", logIds);
    }

    // ================= 患者端 =================
    public List<Map<String, Object>> patientList(Map<String, Object> query) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT dept_id FROM patient_profile WHERE id=?", patientId);
        StringBuilder sql = new StringBuilder("SELECT a.id, a.category_code, a.title, a.cover_file_id, a.summary, a.content_html, a.published_at, " +
                "(SELECT COUNT(*) FROM edu_push_log l WHERE l.article_id=a.id AND l.patient_id=? AND l.deleted=0) AS pushed_count, " +
                "(SELECT COUNT(*) FROM edu_push_log l WHERE l.article_id=a.id AND l.patient_id=? AND l.deleted=0 AND l.is_read=1) AS read_count " +
                "FROM edu_article a WHERE a.deleted=0 AND a.dept_id=? AND a.publish_status='PUBLISHED'");
        List<Object> args = new ArrayList<>();
        args.add(patientId); args.add(patientId); args.add(patient.get("deptId"));
        String category = Req.str(query, "categoryCode");
        if (category != null) { sql.append(" AND a.category_code=?"); args.add(category); }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) { sql.append(" AND (a.title LIKE ? OR a.summary LIKE ?)"); args.add(Req.like(keyword)); args.add(Req.like(keyword)); }
        sql.append(" ORDER BY a.published_at DESC, a.id DESC");
        List<Map<String, Object>> rows = db.list(sql.toString(), args.toArray());
        for (Map<String, Object> r : rows) {
            boolean pushed = Db.asInt(r.get("pushedCount")) != null && Db.asInt(r.get("pushedCount")) > 0;
            r.put("pushed", pushed);
            r.put("isRead", pushed && Db.asInt(r.get("readCount")) != null && Db.asInt(r.get("readCount")) > 0);
        }
        return rows;
    }

    @Transactional
    public Map<String, Object> patientDetail(Long id) {
        Long patientId = scope.currentPatientId();
        Map<String, Object> patient = db.one("SELECT dept_id FROM patient_profile WHERE id=?", patientId);
        Map<String, Object> article = db.one("SELECT * FROM edu_article WHERE id=? AND deleted=0 AND dept_id=?", id, patient.get("deptId"));
        if (article == null || !"PUBLISHED".equals(article.get("publishStatus"))) throw BizException.notFound("宣教文章不存在或已下线");
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE edu_push_log SET is_read=1, read_at=?, update_time=? WHERE article_id=? AND patient_id=? AND is_read=0 AND deleted=0",
                now, now, id, patientId);
        article.put("readAt", now);
        return article;
    }
}