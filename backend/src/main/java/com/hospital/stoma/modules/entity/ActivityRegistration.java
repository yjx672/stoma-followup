package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ACT 模块表 activity_registration 对应实体。 */
@Data
@TableName("activity_registration")
public class ActivityRegistration {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long activityId;
    private Long patientId;
    private String applicantName;
    private String phoneMasked;
    private String phoneCipher;
    private java.time.LocalDateTime submittedAt;
    private String status;
    private String cancelReason;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
