package com.hospital.stoma.modules.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/** FOLLOW 模块表 followup_record_answer 对应实体。 */
@Data
@TableName("followup_record_answer")
public class FollowupRecordAnswer {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long recordId;
    private Long scaleItemId;
    private Long scaleOptionId;
    private String optionTextSnap;
    private java.math.BigDecimal score;
    private String textAnswer;
    private java.time.LocalDateTime createTime;
    private java.time.LocalDateTime updateTime;
    private Long createBy;
    private Long updateBy;
    @TableLogic
    private Integer deleted;
}
