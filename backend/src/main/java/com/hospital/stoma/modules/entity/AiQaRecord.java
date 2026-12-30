package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** AI 模块表 ai_qa_record 对应实体。 */
@Data
@TableName("ai_qa_record")
public class AiQaRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long patientId;
    private Long deptId;
    private String sessionKey;
    private String questionText;
    private String attachmentFileIds;
    private Integer hitEmergency;
    private String matchedKeyword;
    private String answerText;
    private String sourceType;
    private String citedKbIds;
    private Integer degraded;
    private Integer latencyMs;
    private Long ticketId;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
