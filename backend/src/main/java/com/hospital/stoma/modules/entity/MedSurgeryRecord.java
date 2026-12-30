package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** MED 模块表 med_surgery_record 对应实体。 */
@Data
@TableName("med_surgery_record")
public class MedSurgeryRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private Long staffId;
    private java.time.LocalDate surgeryDate;
    private String surgeryName;
    private String stomaTypeCode;
    private String stomaPosition;
    private String diseaseCode;
    private java.time.LocalDate dischargeDate;
    private String complicationNote;
    private String remark;
    private String status;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
