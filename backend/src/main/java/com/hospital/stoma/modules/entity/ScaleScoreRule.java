package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SCALE 模块表 scale_score_rule 对应实体。 */
@Data
@TableName("scale_score_rule")
public class ScaleScoreRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scaleId;
    private String ruleScope;
    private String dimensionCode;
    private String compareOp;
    private java.math.BigDecimal thresholdMin;
    private java.math.BigDecimal thresholdMax;
    private String riskLevel;
    private Integer suggestHuman;
    private String tipText;
    private Integer priority;
    private String configStatus;
    private Integer version;
    private java.time.LocalDate effectiveDate;
    private Long confirmedBy;
    private java.time.LocalDateTime confirmedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
