package com.hospital.stoma.security;

import com.hospital.stoma.common.BizException;
import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.ErrorCode;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.Map;

/** 三类角色的数据权限校验：患者仅本人、医护仅主管患者、科室负责人仅本科室。 */
@Service
public class DataScopeService {
    private final Db db;

    public DataScopeService(Db db) {
        this.db = db;
    }

    public AuthPrincipal current() {
        return SecurityUtils.current();
    }

    public boolean isAdmin() {
        return SecurityUtils.isAdmin();
    }

    public boolean isMedical() {
        return SecurityUtils.hasRole("MEDICAL");
    }

    public boolean isPatient() {
        return SecurityUtils.hasRole("PATIENT");
    }

    public void requireAdmin() {
        if (!isAdmin()) throw new AccessDeniedException("仅科室负责人可执行该操作");
    }

    public void requireStaff() {
        if (!SecurityUtils.isStaff()) throw new AccessDeniedException("仅医护或科室负责人可访问");
    }

    public Long deptId() {
        Long deptId = current().getDeptId();
        if (deptId == null) throw new AccessDeniedException("当前账号未归属科室");
        return deptId;
    }

    public Long staffId() {
        AuthPrincipal p = current();
        if (p.getStaffId() != null) return p.getStaffId();
        Long id = Db.asLong(db.str("SELECT id FROM org_staff_profile WHERE user_id=? AND deleted=0", p.getUserId()));
        if (id == null) throw new AccessDeniedException("当前账号未关联医护档案");
        return id;
    }

    public Long currentPatientId() {
        AuthPrincipal p = current();
        if (!"PATIENT".equals(p.getRole())) throw new AccessDeniedException("仅患者账号可访问");
        Map<String, Object> row = db.one("SELECT id FROM patient_profile WHERE user_id=? AND deleted=0", p.getUserId());
        if (row == null) throw new BizException(ErrorCode.PATIENT_TOKEN_INVALID, "请联系医护人员重新出示绑定码");
        return Db.asLong(row.get("id"));
    }

    public Map<String, Object> patientForStaff(Long patientId) {
        if (!SecurityUtils.isStaff()) throw new AccessDeniedException("仅医护或科室负责人可访问");
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw new BizException(ErrorCode.NOT_FOUND, "患者不存在");
        checkStaffPatient(patient);
        return patient;
    }

    public Map<String, Object> patientForCurrent(Long patientId) {
        AuthPrincipal p = current();
        Map<String, Object> patient = db.one("SELECT * FROM patient_profile WHERE id=? AND deleted=0", patientId);
        if (patient == null) throw new BizException(ErrorCode.NOT_FOUND, "患者不存在");
        if ("PATIENT".equals(p.getRole())) {
            if (patient.get("userId") == null || !Db.asLong(patient.get("userId")).equals(p.getUserId())) {
                throw new AccessDeniedException("无权访问该患者数据");
            }
            return patient;
        }
        if (!SecurityUtils.isStaff()) throw new AccessDeniedException("无权访问该患者数据");
        checkStaffPatient(patient);
        return patient;
    }

    public void checkStaffPatient(Map<String, Object> patient) {
        AuthPrincipal p = current();
        if ("DEPT_ADMIN".equals(p.getRole())) {
            if (patient.get("deptId") == null || !Db.asLong(patient.get("deptId")).equals(p.getDeptId())) {
                throw new AccessDeniedException("无权访问其他科室患者数据");
            }
            return;
        }
        if ("MEDICAL".equals(p.getRole())) {
            Long staffId = p.getStaffId();
            if (staffId == null || patient.get("ownerStaffId") == null || !Db.asLong(patient.get("ownerStaffId")).equals(staffId)) {
                throw new AccessDeniedException("无权访问非本人主管患者数据");
            }
            return;
        }
        throw new AccessDeniedException("无权访问该患者数据");
    }

    public void checkDept(Long deptId) {
        AuthPrincipal p = current();
        if (!SecurityUtils.isStaff()) throw new AccessDeniedException("仅医护或科室负责人可访问");
        if (p.getRole().equals("MEDICAL")) return; // 医护本科室共享数据在查询条件中限定
        if (deptId == null || !deptId.equals(p.getDeptId())) throw new AccessDeniedException("无权访问其他科室数据");
    }
}