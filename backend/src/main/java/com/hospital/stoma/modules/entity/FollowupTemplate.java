package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SCALE 模块表 followup_template 对应实体。 */
@Data
@TableName("followup_template")
public class FollowupTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long hospitalId;
    private Long deptId;
    private String templateCode;
    private String templateName;
    private String diseaseCode;
    private Integer isDefault;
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
