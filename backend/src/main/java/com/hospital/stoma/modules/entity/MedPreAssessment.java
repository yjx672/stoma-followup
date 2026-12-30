package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** MED 模块表 med_pre_assessment 对应实体。 */
@Data
@TableName("med_pre_assessment")
public class MedPreAssessment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private Long staffId;
    private java.time.LocalDate assessDate;
    private String selfCareLevel;
    private String familySupport;
    private String summary;
    private String status;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
