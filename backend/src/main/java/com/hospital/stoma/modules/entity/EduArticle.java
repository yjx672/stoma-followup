package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** EDU 模块表 edu_article 对应实体。 */
@Data
@TableName("edu_article")
public class EduArticle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String categoryCode;
    private String title;
    private Long coverFileId;
    private String summary;
    private String contentHtml;
    private String publishStatus;
    private Long publishedBy;
    private java.time.LocalDateTime publishedAt;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
