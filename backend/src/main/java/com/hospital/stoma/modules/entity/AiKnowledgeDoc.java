package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** AI 模块表 ai_knowledge_doc 对应实体。 */
@Data
@TableName("ai_knowledge_doc")
public class AiKnowledgeDoc {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String docTitle;
    private String categoryCode;
    private String keywords;
    private String content;
    private Long sourceEduId;
    private String publishStatus;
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
