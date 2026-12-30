package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** REPORT 模块表 rehab_report 对应实体。 */
@Data
@TableName("rehab_report")
public class RehabReport {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private String reportNo;
    private java.time.LocalDate periodStart;
    private java.time.LocalDate periodEnd;
    private java.math.BigDecimal ontimeRate;
    private Integer completedCount;
    private Integer totalPlanCount;
    private String trendJson;
    private Long pdfFileId;
    private String watermarkText;
    private Long generatedBy;
    private java.time.LocalDateTime generatedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
