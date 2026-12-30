package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SCALE 模块表 scale_option 对应实体。 */
@Data
@TableName("scale_option")
public class ScaleOption {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long scaleId;
    private Long scaleItemId;
    private String optionCode;
    private String optionText;
    private Integer score;
    private Integer sortOrder;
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
