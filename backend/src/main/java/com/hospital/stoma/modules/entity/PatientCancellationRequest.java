package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FLOW 模块表 patient_cancellation_request 对应实体。 */
@Data
@TableName("patient_cancellation_request")
public class PatientCancellationRequest {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private String reason;
    private Long approvalInstanceId;
    private String status;
    private Long approvedBy;
    private java.time.LocalDateTime approvedAt;
    private Long executedBy;
    private java.time.LocalDateTime anonymizedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
