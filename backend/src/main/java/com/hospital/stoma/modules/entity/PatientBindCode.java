package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** BIND 模块表 patient_bind_code 对应实体。 */
@Data
@TableName("patient_bind_code")
public class PatientBindCode {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bindCode;
    private String qrPayload;
    private Long hospitalId;
    private Long deptId;
    private Long staffId;
    private Long patientId;
    private String status;
    private Integer failCount;
    private java.time.LocalDateTime expireAt;
    private java.time.LocalDateTime usedAt;
    private Long usedByPatientId;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
