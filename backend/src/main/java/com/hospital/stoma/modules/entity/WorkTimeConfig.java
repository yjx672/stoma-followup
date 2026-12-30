package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** HUMAN 模块表 work_time_config 对应实体。 */
@Data
@TableName("work_time_config")
public class WorkTimeConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String configType;
    private String weekdayMask;
    private java.time.LocalDate specialDate;
    private java.time.LocalTime workStartTime;
    private java.time.LocalTime workEndTime;
    private String remark;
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
