package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SCALE 模块表 scale_item 对应实体。 */
@Data
@TableName("scale_item")
public class ScaleItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scaleId;
    private String dimensionCode;
    private String dimensionName;
    private Integer itemNo;
    private String questionText;
    private String questionType;
    private Integer requiredFlag;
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
