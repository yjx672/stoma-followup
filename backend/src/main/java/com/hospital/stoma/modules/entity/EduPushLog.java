package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** EDU 模块表 edu_push_log 对应实体。 */
@Data
@TableName("edu_push_log")
public class EduPushLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long articleId;
    private Long patientId;
    private Long pushedBy;
    private String pushChannel;
    private Integer isRead;
    private java.time.LocalDateTime readAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
