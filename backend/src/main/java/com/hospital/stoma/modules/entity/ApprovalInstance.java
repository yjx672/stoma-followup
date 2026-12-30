package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FLOW 模块表 approval_instance 对应实体。 */
@Data
@TableName("approval_instance")
public class ApprovalInstance {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowId;
    private String flowCode;
    private String bizType;
    private Long bizId;
    private Long applicantId;
    private Integer currentNodeOrder;
    private String status;
    private String historyJson;
    private java.time.LocalDateTime finishedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
