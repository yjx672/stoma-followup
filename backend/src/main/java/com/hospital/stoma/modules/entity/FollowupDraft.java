package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FOLLOW 模块表 followup_draft 对应实体。 */
@Data
@TableName("followup_draft")
public class FollowupDraft {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Long patientId;
    private Long scaleId;
    private Integer currentItemNo;
    private String answersJson;
    private java.time.LocalDateTime expireAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
