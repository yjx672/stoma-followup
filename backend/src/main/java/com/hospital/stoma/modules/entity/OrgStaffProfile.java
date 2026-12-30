package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ORG 模块表 org_staff_profile 对应实体。 */
@Data
@TableName("org_staff_profile")
public class OrgStaffProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long hospitalId;
    private Long deptId;
    private String staffNo;
    private String realName;
    private String staffPosition;
    private String title;
    private String phoneMasked;
    private Integer workStatus;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
