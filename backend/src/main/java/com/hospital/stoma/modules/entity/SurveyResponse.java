package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** SURVEY 模块表 survey_response 对应实体。 */
@Data
@TableName("survey_response")
public class SurveyResponse {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String q1Option;
    private String q2Option;
    private String q3Option;
    private String q4Option;
    private String q5Option;
    private String suggestion;
    private java.time.LocalDate submitDate;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
