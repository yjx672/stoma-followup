package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** ORG 模块表 org_hospital 对应实体。 */
@Data
@TableName("org_hospital")
public class OrgHospital {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String hospitalCode;
    private String hospitalName;
    private String levelName;
    private Integer status;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
