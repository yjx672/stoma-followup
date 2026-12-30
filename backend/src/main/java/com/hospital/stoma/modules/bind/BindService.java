package com.hospital.stoma.modules.bind;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.CryptoService;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import com.hospital.stoma.common.PageResult;
import com.hospital.stoma.common.QrService;
import com.hospital.stoma.common.Req;
import com.hospital.stoma.config.AppProperties;
import com.hospital.stoma.security.AccessAuditService;
import com.hospital.stoma.security.DataScopeService;
import com.hospital.stoma.security.JwtService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class BindService {
    private final Db db;
    private final CryptoService crypto;
    private final QrService qrService;
    private final JwtService jwtService;
    private final DataScopeService scope;
    private final AccessAuditService audit;
    private final AppProperties props;
    private final SecureRandom random = new SecureRandom();

    public BindService(Db db, CryptoService crypto, QrService qrService, JwtService jwtService,
                       DataScopeService scope, AccessAuditService audit, AppProperties props) {
        this.db = db;
        this.crypto = crypto;
        this.qrService = qrService;
        this.jwtService = jwtService;
        this.scope = scope;
        this.audit = audit;
        this.props = props;
    }

    // ================= 绑定码 =================
    @Transactional
    public Map<String, Object> generateCode(Map<String, Object> body) {
        Long staffId = scope.staffId();
        Long patientId = Req.longVal(body, "patientId");
        Long deptId = scope.deptId();
        Map<String, Object> staff = db.one("SELECT hospital_id, dept_id FROM org_staff_profile WHERE id=? AND deleted=0", staffId);
        if (staff == null) throw BizException.badRequest("医护档案不存在");
        if (patientId != null) {
            Map<String, Object> p = scope.patientForStaff(patientId);
            deptId = Db.asLong(p.get("deptId"));
            if (!"ACTIVE".equals(p.get("accountStatus"))) throw BizException.badRequest("患者账号已注销或停用，无法生成绑定码");
        }
        return createCodeInternal(staffId, Db.asLong(staff.get("hospitalId")), deptId, patientId);
    }

    private Map<String, Object> createCodeInternal(Long staffId, Long hospitalId, Long deptId, Long patientId) {
        String code = null;
        for (int i = 0; i < 30; i++) {
            String candidate = String.format("%06d", random.nextInt(1_000_000));
            if (db.count("SELECT COUNT(*) FROM patient_bind_code WHERE bind_code=? AND status='ACTIVE' AND deleted=0", candidate) == 0) {
                code = candidate;
                break;
            }
        }
        if (code == null) throw new IllegalStateException("绑定码生成失败，请重试");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireAt = now.plusHours(24);
        String qrPayload = props.getPublicBaseUrl() + "/bind?code=" + code;
        long id = db.insert("INSERT INTO patient_bind_code(bind_code, qr_payload, hospital_id, dept_id, staff_id, patient_id, status, fail_count, expire_at, create_time, update_time) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                code, qrPayload, hospitalId, deptId, staffId, patientId, "ACTIVE", 0, expireAt, now, now);
        Map<String, Object> vo = new LinkedHashMap<>();
        vo.put("id", id);
        vo.put("bindCode", code);
        vo.put("qrPayload", qrPayload);
        vo.put("qrBase64", qrService.pngBase64(qrPayload, 260));
        vo.put("hospitalId", hospitalId);
        vo.put("deptId", deptId);
        vo.put("staffId", staffId);
        vo.put("patientId", patientId);
        vo.put("status", "ACTIVE");
        vo.put("expireAt", expireAt);
        audit.log("BIND", "BIND_CREATE", "PATIENT_BIND_CODE", id, "SUCCESS", "生成6位绑定码（24小时有效）", null);
        return vo;
    }

    public PageResult<Map<String, Object>> listCodes(Map<String, Object> query) {
        Long staffId = scope.staffId();
        Long deptId = scope.deptId();
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE c.deleted=0 AND c.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(deptId);
        if (!scope.isAdmin()) {
            where.append(" AND (c.staff_id=? OR p.owner_staff_id=?)");
            args.add(staffId); args.add(staffId);
        }
        String status = Req.str(query, "status");
        if (status != null) { where.append(" AND c.status=?"); args.add(status); }
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND c.patient_id=?"); args.add(patientId); }
        String bindCode = Req.str(query, "bindCode");
        if (bindCode != null) { where.append(" AND c.bind_code=?"); args.add(bindCode); }
        String from = " FROM patient_bind_code c LEFT JOIN patient_profile p ON p.id=c.patient_id " +
                "LEFT JOIN org_staff_profile s ON s.id=c.staff_id LEFT JOIN org_department d ON d.id=c.dept_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT c.id, c.bind_code, c.qr_payload, c.hospital_id, c.dept_id, c.staff_id, c.patient_id, c.status, " +
                "c.fail_count, c.expire_at, c.used_at, c.used_by_patient_id, c.create_time, p.patient_name, p.phone_masked, " +
                "s.real_name AS staff_name, d.dept_name" + from + where + " ORDER BY c.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    // ================= 患者扫码绑定 / 免密换票 =================
    @Transactional
    public Map<String, Object> bind(Map<String, Object> body, String userAgent) {
        String bindCode = Req.strReq(body, "bindCode", "绑定码");
        String phone = Req.strReq(body, "phone", "手机号");
        crypto.validatePhone(phone);
        Map<String, Object> code = db.one("SELECT * FROM patient_bind_code WHERE bind_code=? AND deleted=0 ORDER BY id DESC LIMIT 1", bindCode);
        if (code == null) throw new BizException(ErrorCode.BIND_CODE_INVALID, "绑定码无效或已失效，请重新获取");
        if (!"ACTIVE".equals(code.get("status"))) {
            throw new BizException(ErrorCode.BIND_CODE_INVALID, "绑定码无效或已失效，请重新获取");
        }
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireAt = Db.asDateTime(code.get("expireAt"));
        if (expireAt != null && expireAt.isBefore(now)) {
            db.update("UPDATE patient_bind_code SET status='EXPIRED', update_time=? WHERE id=?", now, code.get("id"));
            throw new BizException(ErrorCode.BIND_CODE_INVALID, "绑定码已过期，请重新获取");
        }
        if (Db.asInt(code.get("failCount")) >= 5) {
            db.update("UPDATE patient_bind_code SET status='REVOKED', update_time=? WHERE id=?", now, code.get("id"));
            throw new BizException(ErrorCode.BIND_CODE_LOCKED, "绑定码错误次数已达上限，请联系医护重新生成");
        }
        String phoneHash = crypto.phoneHash(phone);
        String phoneCipher = crypto.encryptPhone(phone);
        String phoneMasked = crypto.maskPhone(phone);
        Long codePatientId = Db.asLong(code.get("patientId"));
        Map<String, Object> patient = null;
        if (codePatientId != null) {
            patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", codePatientId);
            if (patient == null || !"ACTIVE".equals(patient.get("accountStatus"))) {
                throw new BizException(ErrorCode.BIND_CODE_INVALID, "患者档案不可用，请联系医护人员");
            }
            String archivedHash = (String) patient.get("phoneHash");
            if (archivedHash != null && !archivedHash.equals(phoneHash)) {
                int fail = Db.asInt(code.get("failCount")) + 1;
                db.update("UPDATE patient_bind_code SET fail_count=?, status=?, update_time=? WHERE id=?",
                        fail, fail >= 5 ? "REVOKED" : "ACTIVE", now, code.get("id"));
                if (fail >= 5) {
                    throw new BizException(ErrorCode.BIND_CODE_LOCKED, "绑定码错误次数已达上限，请联系医护重新生成");
                }
                throw new BizException(ErrorCode.BIND_CODE_INVALID, "手机号与预留档案不一致，请核对后重试");
            }
            if ("BOUND".equals(patient.get("bindStatus")) && patient.get("userId") != null) {
                throw BizException.conflict("该患者档案已绑定设备，如需重新绑定请联系医护重置");
            }
        } else {
            patient = db.one("SELECT * FROM patient_profile WHERE phone_hash=? AND dept_id=? AND deleted=0 AND account_status='ACTIVE' ORDER BY id LIMIT 1",
                    phoneHash, code.get("deptId"));
            if (patient != null && "BOUND".equals(patient.get("bindStatus"))) {
                throw BizException.conflict("该手机号对应的患者档案已绑定设备，请联系医护重置绑定");
            }
        }

        Long patientId;
        String patientName = Req.str(body, "patientName");
        if (patient == null) {
            if (patientName == null) patientName = "患者" + phone.substring(phone.length() - 4);
            patientId = db.insert("INSERT INTO patient_profile(user_id, hospital_id, dept_id, owner_staff_id, patient_name, phone_cipher, phone_hash, " +
                            "phone_masked, disease_code, discharge_date, bind_status, account_status, create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    null, code.get("hospitalId"), code.get("deptId"), code.get("staffId"), patientName, phoneCipher, phoneHash,
                    phoneMasked, null, null, "UNBOUND", "ACTIVE", now, now);
        } else {
            patientId = Db.asLong(patient.get("id"));
            if (patientName == null && patient.get("patientName") != null) patientName = String.valueOf(patient.get("patientName"));
            db.update("UPDATE patient_profile SET patient_name=?, phone_cipher=COALESCE(phone_cipher, ?), phone_hash=COALESCE(phone_hash, ?), " +
                            "phone_masked=COALESCE(phone_masked, ?), bind_status='BOUND', update_time=? WHERE id=?",
                    patientName, phoneCipher, phoneHash, phoneMasked, now, patientId);
        }

        Long userId;
        Object existingUserId = patient == null ? null : patient.get("userId");
        if (existingUserId == null) {
            userId = db.insert("INSERT INTO sys_user(username, password_hash, user_type, display_name, phone_masked, hospital_id, dept_id, status, " +
                            "pwd_must_change, login_fail_count, token_version, create_time, update_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    "pt_" + patientId, null, "PATIENT", patientName, phoneMasked, code.get("hospitalId"), code.get("deptId"),
                    "ACTIVE", 0, 0, 1, now, now);
            db.update("UPDATE patient_profile SET user_id=?, bind_status='BOUND', update_time=? WHERE id=?", userId, now, patientId);
        } else {
            userId = Db.asLong(existingUserId);
            Map<String, Object> u = db.one("SELECT status, user_type FROM sys_user WHERE id=? AND deleted=0", userId);
            if (u == null || !"ACTIVE".equals(u.get("status"))) {
                throw new BizException(ErrorCode.BIND_CODE_INVALID, "患者账号已停用或注销，请联系医护人员");
            }
            db.update("UPDATE patient_profile SET bind_status='BOUND', update_time=? WHERE id=?", now, patientId);
        }

        db.update("UPDATE patient_bind_code SET status='USED', used_at=?, used_by_patient_id=?, update_time=? WHERE id=?", now, patientId, now, code.get("id"));
        revokeDeviceTokens(patientId, "REBIND", now);
        String rawDeviceToken = randomToken();
        String ua = userAgent == null ? null : (userAgent.length() > 250 ? userAgent.substring(0, 250) : userAgent);
        db.insert("INSERT INTO patient_device_token(patient_id, user_id, token_hash, status, issued_at, device_ua, create_time, update_time) " +
                        "VALUES (?,?,?,?,?,?,?,?)",
                patientId, userId, crypto.sha256Hex(rawDeviceToken), "ACTIVE", now, ua, now, now);
        insertLog(patientId, Db.asLong(code.get("id")), "BIND", null, Db.asLong(code.get("staffId")), "患者扫码绑定", Db.asLong(code.get("staffId")));
        Integer tokenVersion = Db.asInt(db.str("SELECT token_version FROM sys_user WHERE id=?", userId));
        Long deptId = Db.asLong(code.get("deptId"));
        String jwt = jwtService.createToken(userId, "PATIENT", deptId, tokenVersion == null ? 1 : tokenVersion);
        audit.log("BIND", "PATIENT_BIND", "PATIENT", patientId, "SUCCESS", "患者完成扫码绑定", null);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("jwt", jwt);
        data.put("expiresIn", jwtService.expiresInSeconds());
        data.put("patientDeviceToken", rawDeviceToken);
        data.put("patientSummary", patientSummary(patientId));
        return data;
    }

    @Transactional
    public Map<String, Object> autoLogin(String deviceToken) {
        if (deviceToken == null || deviceToken.isBlank()) {
            throw new BizException(ErrorCode.PATIENT_TOKEN_INVALID, "请联系医护人员重新出示绑定码");
        }
        String hash = crypto.sha256Hex(deviceToken.trim());
        Map<String, Object> row = db.one("SELECT dt.id AS token_id, dt.patient_id, dt.user_id, p.bind_status, p.account_status, p.dept_id, u.status AS user_status, u.token_version " +
                "FROM patient_device_token dt JOIN patient_profile p ON p.id=dt.patient_id JOIN sys_user u ON u.id=dt.user_id " +
                "WHERE dt.token_hash=? AND dt.status='ACTIVE' AND dt.deleted=0 AND p.deleted=0 AND u.deleted=0", hash);
        if (row == null || !"ACTIVE".equals(row.get("accountStatus")) || !"ACTIVE".equals(row.get("userStatus"))
                || !"BOUND".equals(row.get("bindStatus"))) {
            throw new BizException(ErrorCode.PATIENT_TOKEN_INVALID, "请联系医护人员重新出示绑定码");
        }
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE patient_device_token SET last_used_at=?, update_time=? WHERE id=?", now, now, row.get("tokenId"));
        String jwt = jwtService.createToken(Db.asLong(row.get("userId")), "PATIENT", Db.asLong(row.get("deptId")), Db.asInt(row.get("tokenVersion")));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("jwt", jwt);
        data.put("expiresIn", jwtService.expiresInSeconds());
        data.put("patientSummary", patientSummary(Db.asLong(row.get("patientId"))));
        return data;
    }

    // ================= 解绑 / 改绑 / 重置 / 合并 =================
    @Transactional
    public Map<String, Object> unbind(Long patientId, Map<String, Object> body) {
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDateTime now = LocalDateTime.now();
        String reason = Req.str(body, "reason");
        revokeDeviceTokens(patientId, "UNBIND", now);
        bumpPatientTokenVersion(patient, now);
        db.update("UPDATE patient_profile SET bind_status='UNBUNDLED', update_time=? WHERE id=?", now, patientId);
        insertLog(patientId, null, "UNBIND", Db.asLong(patient.get("ownerStaffId")), null,
                reason == null ? "医护解除绑定" : reason, scope.staffId());
        audit.log("BIND", "PATIENT_UNBIND", "PATIENT", patientId, "SUCCESS", reason == null ? "解绑患者设备" : reason, null);
        return Req.map("patientId", patientId, "bindStatus", "UNBUNDLED");
    }

    @Transactional
    public Map<String, Object> rebind(Long patientId, Map<String, Object> body) {
        Map<String, Object> patient = scope.patientForStaff(patientId);
        Long newStaffId = Req.longReq(body, "staffId", "目标主管医护");
        Map<String, Object> target = db.one("SELECT id, user_id, dept_id, real_name FROM org_staff_profile WHERE id=? AND deleted=0 AND work_status=1", newStaffId);
        if (target == null) throw BizException.badRequest("目标医护人员不存在或已停用");
        if (!Db.asLong(target.get("deptId")).equals(Db.asLong(patient.get("deptId")))) {
            throw BizException.badRequest("只能改绑给同科室医护人员");
        }
        LocalDateTime now = LocalDateTime.now();
        Long oldStaffId = Db.asLong(patient.get("ownerStaffId"));
        db.update("UPDATE patient_profile SET owner_staff_id=?, bind_status='UNBUNDLED', update_time=? WHERE id=?", newStaffId, now, patientId);
        revokeDeviceTokens(patientId, "REBIND", now);
        bumpPatientTokenVersion(patient, now);
        String reason = Req.str(body, "reason");
        insertLog(patientId, null, "REBIND", oldStaffId, newStaffId, reason == null ? "变更主管医护" : reason, scope.staffId());
        audit.log("BIND", "PATIENT_REBIND", "PATIENT", patientId, "SUCCESS", "改绑主管医护 " + oldStaffId + " -> " + newStaffId, null);
        return Req.map("patientId", patientId, "ownerStaffId", newStaffId, "bindStatus", "UNBUNDLED");
    }

    @Transactional
    public Map<String, Object> reset(Long patientId, Map<String, Object> body) {
        Map<String, Object> patient = scope.patientForStaff(patientId);
        LocalDateTime now = LocalDateTime.now();
        revokeDeviceTokens(patientId, "STAFF_RESET", now);
        bumpPatientTokenVersion(patient, now);
        db.update("UPDATE patient_profile SET bind_status='UNBUNDLED', update_time=? WHERE id=?", now, patientId);
        String reason = Req.str(body, "reason");
        insertLog(patientId, null, "RESET", Db.asLong(patient.get("ownerStaffId")), null,
                reason == null ? "医护重置绑定关系" : reason, scope.staffId());
        Map<String, Object> staff = db.one("SELECT hospital_id, dept_id FROM org_staff_profile WHERE id=?", scope.staffId());
        Map<String, Object> result = new LinkedHashMap<>(createCodeInternal(scope.staffId(),
                Db.asLong(staff.get("hospitalId")), Db.asLong(staff.get("deptId")), patientId));
        result.put("reset", true);
        audit.log("BIND", "PATIENT_RESET", "PATIENT", patientId, "SUCCESS", "重置绑定并生成新绑定码", null);
        return result;
    }

    @Transactional
    public Map<String, Object> merge(Map<String, Object> body) {
        Long sourceId = Req.longReq(body, "sourcePatientId", "被合并患者ID");
        Long targetId = Req.longReq(body, "targetPatientId", "保留患者ID");
        if (sourceId.equals(targetId)) throw BizException.badRequest("不能合并同一患者");
        Map<String, Object> source = scope.patientForStaff(sourceId);
        Map<String, Object> target = scope.patientForStaff(targetId);
        if (!Db.asLong(source.get("deptId")).equals(Db.asLong(target.get("deptId")))) {
            throw BizException.badRequest("仅支持同科室患者档案合并");
        }
        String phone = Req.str(body, "phone");
        if (phone != null) {
            crypto.validatePhone(phone);
            String hash = crypto.phoneHash(phone);
            if (source.get("phoneHash") != null && !hash.equals(source.get("phoneHash"))) throw BizException.badRequest("手机号与被合并档案不一致");
            if (target.get("phoneHash") != null && !hash.equals(target.get("phoneHash"))) throw BizException.badRequest("手机号与保留档案不一致");
        } else if (source.get("phoneHash") != null && target.get("phoneHash") != null
                && !String.valueOf(source.get("phoneHash")).equals(String.valueOf(target.get("phoneHash")))) {
            throw BizException.badRequest("两份档案手机号不一致，请填入手机号核验后再合并");
        }
        String[] tables = {"followup_plan", "followup_record", "followup_draft", "consult_ticket", "ai_qa_record",
                "edu_push_log", "activity_registration", "survey_task", "rehab_report"};
        Map<String, Object> moved = new LinkedHashMap<>();
        for (String table : tables) {
            int n;
            try {
                n = db.update("UPDATE " + table + " SET patient_id=?, update_time=? WHERE patient_id=? AND deleted=0", targetId, LocalDateTime.now(), sourceId);
            } catch (Exception e) {
                n = 0;
            }
            moved.put(Db.camel(table + "_count"), n);
        }
        LocalDateTime now = LocalDateTime.now();
        db.update("UPDATE patient_profile SET patient_name=CONCAT(patient_name, '(已合并)'), bind_status='UNBUNDLED', update_time=? WHERE id=?",
                now, sourceId);
        revokeDeviceTokens(sourceId, "REBIND", now);
        bumpPatientTokenVersion(source, now);
        Object sourceUser = source.get("userId");
        if (sourceUser != null) {
            db.update("UPDATE sys_user SET status='CANCELLED', token_version=token_version+1, update_time=? WHERE id=?", now, sourceUser);
        }
        insertLog(sourceId, null, "MERGE", Db.asLong(source.get("ownerStaffId")), Db.asLong(target.get("ownerStaffId")),
                "合并至患者档案 #" + targetId, scope.staffId());
        audit.log("BIND", "PATIENT_MERGE", "PATIENT", targetId, "SUCCESS", "合并患者档案 #" + sourceId + " -> #" + targetId, null);
        Map<String, Object> res = new LinkedHashMap<>();
        res.put("sourcePatientId", sourceId);
        res.put("targetPatientId", targetId);
        res.put("moved", moved);
        return res;
    }

    public PageResult<Map<String, Object>> listLogs(Map<String, Object> query) {
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE l.deleted=0 AND p.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND p.owner_staff_id=?");
            args.add(scope.staffId());
        }
        Long patientId = Req.longVal(query, "patientId");
        if (patientId != null) { where.append(" AND l.patient_id=?"); args.add(patientId); }
        String actionType = Req.str(query, "actionType");
        if (actionType != null) { where.append(" AND l.action_type=?"); args.add(actionType); }
        String from = " FROM patient_bind_log l JOIN patient_profile p ON p.id=l.patient_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT l.id, l.patient_id, l.bind_code_id, l.action_type, l.from_staff_id, l.to_staff_id, l.reason, " +
                "l.operator_id, l.create_time, p.patient_name, fs.real_name AS from_staff_name, ts.real_name AS to_staff_name " +
                "FROM patient_bind_log l JOIN patient_profile p ON p.id=l.patient_id " +
                "LEFT JOIN org_staff_profile fs ON fs.id=l.from_staff_id LEFT JOIN org_staff_profile ts ON ts.id=l.to_staff_id" +
                where + " ORDER BY l.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    // ================= 患者档案 =================
    public PageResult<Map<String, Object>> listPatients(Map<String, Object> query) {
        int pageNum = Req.pageNum(query), pageSize = Req.pageSize(query);
        StringBuilder where = new StringBuilder(" WHERE p.deleted=0 AND p.dept_id=?");
        List<Object> args = new ArrayList<>();
        args.add(scope.deptId());
        if (!scope.isAdmin()) {
            where.append(" AND p.owner_staff_id=?");
            args.add(scope.staffId());
        }
        String keyword = Req.str(query, "keyword");
        if (keyword != null) {
            where.append(" AND (p.patient_name LIKE ? OR p.admission_no LIKE ? OR p.phone_masked LIKE ?)");
            String like = Req.like(keyword);
            args.add(like); args.add(like); args.add(like);
        }
        String bindStatus = Req.str(query, "bindStatus");
        if (bindStatus != null) { where.append(" AND p.bind_status=?"); args.add(bindStatus); }
        String accountStatus = Req.str(query, "accountStatus");
        if (accountStatus != null) { where.append(" AND p.account_status=?"); args.add(accountStatus); }
        String diseaseCode = Req.str(query, "diseaseCode");
        if (diseaseCode != null) { where.append(" AND p.disease_code=?"); args.add(diseaseCode); }
        String from = " FROM patient_profile p LEFT JOIN org_staff_profile s ON s.id=p.owner_staff_id LEFT JOIN org_department d ON d.id=p.dept_id";
        long total = db.count("SELECT COUNT(*)" + from + where, args.toArray());
        List<Object> qArgs = new ArrayList<>(args);
        qArgs.add(pageSize); qArgs.add((pageNum - 1) * pageSize);
        List<Map<String, Object>> rows = db.list("SELECT p.id, p.user_id, p.hospital_id, p.dept_id, p.owner_staff_id, p.patient_name, p.phone_masked, " +
                "p.gender, p.birth_ym, p.admission_no, p.disease_code, p.discharge_date, p.bind_status, p.account_status, p.anonymized_at, " +
                "s.real_name AS owner_staff_name, d.dept_name" + from + where + " ORDER BY p.id DESC LIMIT ? OFFSET ?", qArgs.toArray());
        return PageResult.of(total, pageNum, pageSize, rows);
    }

    public Map<String, Object> getPatient(Long patientId) {
        Map<String, Object> p = scope.patientForStaff(patientId);
        Map<String, Object> detail = patientSummary(patientId);
        detail.put("admissionNo", p.get("admissionNo"));
        detail.put("birthYm", p.get("birthYm"));
        detail.put("anonymizedAt", p.get("anonymizedAt"));
        return detail;
    }

    @Transactional
    public Map<String, Object> createPatient(Map<String, Object> body) {
        Long staffId = scope.staffId();
        Map<String, Object> staff = db.one("SELECT hospital_id, dept_id FROM org_staff_profile WHERE id=?", staffId);
        if (staff == null) throw BizException.badRequest("医护档案不存在");
        String patientName = Req.strReq(body, "patientName", "患者姓名");
        String phone = Req.strReq(body, "phone", "手机号");
        crypto.validatePhone(phone);
        String hash = crypto.phoneHash(phone);
        if (db.count("SELECT COUNT(*) FROM patient_profile WHERE phone_hash=? AND dept_id=? AND deleted=0 AND account_status='ACTIVE'", hash, staff.get("deptId")) > 0) {
            throw BizException.conflict("该手机号已存在患者档案，请使用档案合并或直接在原档案上维护");
        }
        Long ownerStaffId = Req.longVal(body, "ownerStaffId");
        if (ownerStaffId == null) ownerStaffId = staffId;
        Map<String, Object> owner = db.one("SELECT dept_id FROM org_staff_profile WHERE id=? AND deleted=0", ownerStaffId);
        if (owner == null || !Db.asLong(owner.get("deptId")).equals(scope.deptId())) {
            throw BizException.badRequest("主管医护必须属于本科室");
        }
        LocalDateTime now = LocalDateTime.now();
        String gender = Req.str(body, "gender");
        String birthYm = Req.str(body, "birthYm");
        if (birthYm != null && !birthYm.matches("^\\d{4}-\\d{2}$")) throw BizException.badRequest("出生年月格式应为 yyyy-MM");
        long id = db.insert("INSERT INTO patient_profile(user_id, hospital_id, dept_id, owner_staff_id, patient_name, phone_cipher, phone_hash, phone_masked, " +
                        "gender, birth_ym, admission_no, disease_code, discharge_date, bind_status, account_status, create_time, update_time, create_by) " +
                        "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                null, staff.get("hospitalId"), scope.deptId(), ownerStaffId, patientName, crypto.encryptPhone(phone), hash, crypto.maskPhone(phone),
                gender == null ? "UNKNOWN" : gender, birthYm, Req.str(body, "admissionNo"), Req.str(body, "diseaseCode"),
                Req.date(body, "dischargeDate"), "UNBOUND", "ACTIVE", now, now, scope.current().getUserId());
        audit.log("BIND", "PATIENT_CREATE", "PATIENT", id, "SUCCESS", "新建患者档案", null);
        return patientSummary(id);
    }

    @Transactional
    public Map<String, Object> updatePatient(Long patientId, Map<String, Object> body) {
        Map<String, Object> p = scope.patientForStaff(patientId);
        LocalDateTime now = LocalDateTime.now();
        List<String> sets = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (body.containsKey("patientName")) {
            String v = Req.strReq(body, "patientName", "患者姓名");
            sets.add("patient_name=?"); args.add(v);
        }
        if (body.containsKey("phone")) {
            String phone = Req.strReq(body, "phone", "手机号");
            crypto.validatePhone(phone);
            String hash = crypto.phoneHash(phone);
            if (db.count("SELECT COUNT(*) FROM patient_profile WHERE phone_hash=? AND dept_id=? AND id<>? AND deleted=0 AND account_status='ACTIVE'",
                    hash, p.get("deptId"), patientId) > 0) {
                throw BizException.conflict("该手机号已被其他患者档案使用");
            }
            sets.add("phone_cipher=?"); args.add(crypto.encryptPhone(phone));
            sets.add("phone_hash=?"); args.add(hash);
            sets.add("phone_masked=?"); args.add(crypto.maskPhone(phone));
            if (p.get("userId") != null) {
                db.update("UPDATE sys_user SET phone_masked=?, update_time=? WHERE id=?", crypto.maskPhone(phone), now, p.get("userId"));
            }
        }
        if (body.containsKey("gender")) { sets.add("gender=?"); args.add(Req.str(body, "gender")); }
        if (body.containsKey("birthYm")) {
            String v = Req.str(body, "birthYm");
            if (v != null && !v.matches("^\\d{4}-\\d{2}$")) throw BizException.badRequest("出生年月格式应为 yyyy-MM");
            sets.add("birth_ym=?"); args.add(v);
        }
        if (body.containsKey("admissionNo")) { sets.add("admission_no=?"); args.add(Req.str(body, "admissionNo")); }
        if (body.containsKey("diseaseCode")) { sets.add("disease_code=?"); args.add(Req.str(body, "diseaseCode")); }
        if (body.containsKey("dischargeDate")) { sets.add("discharge_date=?"); args.add(Req.date(body, "dischargeDate")); }
        if (body.containsKey("ownerStaffId")) {
            Long ownerStaffId = Req.longVal(body, "ownerStaffId");
            if (ownerStaffId == null) throw BizException.badRequest("主管医护不能为空");
            Map<String, Object> owner = db.one("SELECT dept_id FROM org_staff_profile WHERE id=? AND deleted=0", ownerStaffId);
            if (owner == null || !Db.asLong(owner.get("deptId")).equals(scope.deptId())) throw BizException.badRequest("主管医护必须属于本科室");
            sets.add("owner_staff_id=?"); args.add(ownerStaffId);
        }
        if (!sets.isEmpty()) {
            sets.add("update_time=?"); args.add(now);
            args.add(patientId);
            db.update("UPDATE patient_profile SET " + String.join(", ", sets) + " WHERE id=?", args.toArray());
            audit.log("BIND", "PATIENT_UPDATE", "PATIENT", patientId, "SUCCESS", "更新患者档案", null);
        }
        return patientSummary(patientId);
    }

    public Map<String, Object> patientMe() {
        Long patientId = scope.currentPatientId();
        Map<String, Object> p = patientSummary(patientId);
        Map<String, Object> profile = db.one("SELECT birth_ym, admission_no, anonymized_at FROM patient_profile WHERE id=?", patientId);
        if (profile != null) {
            p.put("birthYm", profile.get("birthYm"));
            p.put("admissionNo", profile.get("admissionNo"));
        }
        return p;
    }

    public Map<String, Object> patientSummary(Long patientId) {
        Map<String, Object> p = db.one("SELECT p.id AS patient_id, p.user_id, p.hospital_id, p.dept_id, p.owner_staff_id, p.patient_name, p.phone_masked, p.gender, " +
                "p.birth_ym, p.admission_no, p.disease_code, p.discharge_date, p.bind_status, p.account_status, " +
                "d.dept_name, h.hospital_name, s.real_name AS owner_staff_name, s.title AS owner_staff_title " +
                "FROM patient_profile p LEFT JOIN org_department d ON d.id=p.dept_id LEFT JOIN org_hospital h ON h.id=p.hospital_id " +
                "LEFT JOIN org_staff_profile s ON s.id=p.owner_staff_id WHERE p.id=? AND p.deleted=0", patientId);
        if (p == null) throw BizException.notFound("患者不存在");
        return p;
    }

    // ================= 内部工具 =================
    public void revokeDeviceTokens(Long patientId, String reason, LocalDateTime now) {
        db.update("UPDATE patient_device_token SET status='REVOKED', revoked_at=?, revoke_reason=?, update_time=? WHERE patient_id=? AND status='ACTIVE' AND deleted=0",
                now, reason, now, patientId);
    }

    public void bumpPatientTokenVersion(Map<String, Object> patient, LocalDateTime now) {
        Object userId = patient.get("userId");
        if (userId != null) {
            db.update("UPDATE sys_user SET token_version=token_version+1, update_time=? WHERE id=?", now, userId);
        }
    }

    private void insertLog(Long patientId, Long bindCodeId, String actionType, Long fromStaffId, Long toStaffId, String reason, Long operatorId) {
        LocalDateTime now = LocalDateTime.now();
        db.insert("INSERT INTO patient_bind_log(patient_id, bind_code_id, action_type, from_staff_id, to_staff_id, reason, operator_id, create_time, update_time) " +
                        "VALUES (?,?,?,?,?,?,?,?,?)",
                patientId, bindCodeId, actionType, fromStaffId, toStaffId, reason, operatorId, now, now);
    }

    private String randomToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }
}