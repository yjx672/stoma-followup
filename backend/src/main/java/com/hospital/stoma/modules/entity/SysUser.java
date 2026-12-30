package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ADM 模块表 sys_user 对应实体。 */
@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String userType;
    private String displayName;
    private String phoneMasked;
    private Long hospitalId;
    private Long deptId;
    private String status;
    private Integer pwdMustChange;
    private Integer loginFailCount;
    private java.time.LocalDateTime lockUntil;
    private Integer tokenVersion;
    private java.time.LocalDateTime lastLoginAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
