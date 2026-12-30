package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SCALE 模块表 scale 对应实体。 */
@Data
@TableName("scale")
public class Scale {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long hospitalId;
    private Long deptId;
    private String scaleCode;
    private String scaleName;
    private String description;
    private Integer totalScoreMax;
    private String disclaimerText;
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
