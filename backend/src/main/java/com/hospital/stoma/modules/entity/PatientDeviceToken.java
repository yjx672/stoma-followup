package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** BIND 模块表 patient_device_token 对应实体。 */
@Data
@TableName("patient_device_token")
public class PatientDeviceToken {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long userId;
    private String tokenHash;
    private String status;
    private java.time.LocalDateTime issuedAt;
    private java.time.LocalDateTime lastUsedAt;
    private java.time.LocalDateTime revokedAt;
    private String revokeReason;
    private String deviceUa;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
