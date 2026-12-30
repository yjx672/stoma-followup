package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FLOW 模块表 approval_node 对应实体。 */
@Data
@TableName("approval_node")
public class ApprovalNode {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long flowId;
    private Integer nodeOrder;
    private String nodeCode;
    private String nodeName;
    private String approverRole;
    private String actionType;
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
