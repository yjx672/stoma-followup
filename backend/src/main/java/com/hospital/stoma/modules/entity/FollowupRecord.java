package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FOLLOW 模块表 followup_record 对应实体。 */
@Data
@TableName("followup_record")
public class FollowupRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long patientId;
    private Long deptId;
    private Long scaleId;
    private Integer scaleVersion;
    private String submitRole;
    private Long submitUserId;
    private java.time.LocalDateTime submitTime;
    private String timelinessStatus;
    private Integer isSupplement;
    private String supplementReason;
    private java.math.BigDecimal totalScore;
    private String dimensionScoresJson;
    private Long matchedRuleId;
    private String riskLevel;
    private Integer suggestHuman;
    private String tipTextSnap;
    private String staffNote;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
