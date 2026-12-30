package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** PLAN 模块表 followup_plan 对应实体。 */
@Data
@TableName("followup_plan")
public class FollowupPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private Long ownerStaffId;
    private Long templateId;
    private Long templateItemId;
    private String timepointCode;
    private String timepointName;
    private Long scaleId;
    private String followMethod;
    private java.time.LocalDate originPlanDate;
    private java.time.LocalDate planDate;
    private java.time.LocalDate dischargeDateSnap;
    private Integer adjustCount;
    private String planStatus;
    private String timelinessStatus;
    private Integer isSupplement;
    private java.time.LocalDateTime completedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
