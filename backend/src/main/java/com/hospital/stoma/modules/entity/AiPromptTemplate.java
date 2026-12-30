package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** AI 模块表 ai_prompt_template 对应实体。 */
@Data
@TableName("ai_prompt_template")
public class AiPromptTemplate {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long deptId;
    private String promptCode;
    private String promptName;
    private String systemPrompt;
    private String modelProvider;
    private java.math.BigDecimal temperature;
    private Integer maxTokens;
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
