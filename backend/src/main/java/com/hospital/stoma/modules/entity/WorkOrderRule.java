package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** HUMAN 模块表 work_order_rule 对应实体。 */
@Data
@TableName("work_order_rule")
public class WorkOrderRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String ruleCode;
    private String dispatchMode;
    private Integer responseLimitHours;
    private Integer overdueHighlight;
    private Integer allowTransfer;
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
