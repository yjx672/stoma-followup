package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** PLAN 模块表 followup_plan_adjust_log 对应实体。 */
@Data
@TableName("followup_plan_adjust_log")
public class FollowupPlanAdjustLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long patientId;
    private String changeType;
    private java.time.LocalDate oldPlanDate;
    private java.time.LocalDate newPlanDate;
    private String reason;
    private Long approvalInstanceId;
    private Long operatorId;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
