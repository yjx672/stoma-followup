package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ORG 模块表 org_department 对应实体。 */
@Data
@TableName("org_department")
public class OrgDepartment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long hospitalId;
    private String deptCode;
    private String deptName;
    private Integer isPilot;
    private Integer status;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
