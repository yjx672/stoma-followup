package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** BIND 模块表 patient_profile 对应实体。 */
@Data
@TableName("patient_profile")
public class PatientProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long hospitalId;
    private Long deptId;
    private Long ownerStaffId;
    private String patientName;
    private String phoneCipher;
    private String phoneHash;
    private String phoneMasked;
    private String gender;
    private String birthYm;
    private String admissionNo;
    private String diseaseCode;
    private java.time.LocalDate dischargeDate;
    private String bindStatus;
    private String accountStatus;
    private java.time.LocalDateTime anonymizedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
