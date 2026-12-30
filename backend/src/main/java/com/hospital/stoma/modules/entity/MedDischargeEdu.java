package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** MED 模块表 med_discharge_edu 对应实体。 */
@Data
@TableName("med_discharge_edu")
public class MedDischargeEdu {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private Long staffId;
    private java.time.LocalDate eduDate;
    private String eduArticleIds;
    private String eduContent;
    private Integer patientConfirmed;
    private java.time.LocalDateTime confirmedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
