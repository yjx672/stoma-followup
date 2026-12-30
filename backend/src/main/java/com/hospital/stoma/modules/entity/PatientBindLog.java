package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** BIND 模块表 patient_bind_log 对应实体。 */
@Data
@TableName("patient_bind_log")
public class PatientBindLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long bindCodeId;
    private String actionType;
    private Long fromStaffId;
    private Long toStaffId;
    private String reason;
    private Long operatorId;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
