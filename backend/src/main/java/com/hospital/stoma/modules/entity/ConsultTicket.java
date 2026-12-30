package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** HUMAN 模块表 consult_ticket 对应实体。 */
@Data
@TableName("consult_ticket")
public class ConsultTicket {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String ticketNo;
    private Long patientId;
    private Long deptId;
    private String sourceType;
    private Long sourceRefId;
    private String questionText;
    private String attachmentFileIds;
    private String status;
    private Long assigneeId;
    private java.time.LocalDateTime claimedAt;
    private java.time.LocalDateTime deadlineAt;
    private Integer isOverdue;
    private String replyText;
    private Long repliedBy;
    private java.time.LocalDateTime repliedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
