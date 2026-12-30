package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** REPORT 模块表 file_asset 对应实体。 */
@Data
@TableName("file_asset")
public class FileAsset {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long ownerPatientId;
    private Long deptId;
    private String bizType;
    private String origName;
    private String storagePath;
    private String contentType;
    private Long sizeBytes;
    private String sha256;
    private Integer isPublic;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
