package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ADM 模块表 sys_oper_log 对应实体。 */
@Data
@TableName("sys_oper_log")
public class SysOperLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorId;
    private String operatorRole;
    private Long deptId;
    private String module;
    private String action;
    private String bizType;
    private Long bizId;
    private String requestMethod;
    private String requestUri;
    private String clientIp;
    private String resultStatus;
    private String content;
    private Integer costMs;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
