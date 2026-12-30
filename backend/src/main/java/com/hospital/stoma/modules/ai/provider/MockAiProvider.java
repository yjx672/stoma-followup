package com.hospital.stoma.modules.ai.provider;

import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class MockAiProvider implements AiProvider {
    @Override
    public String name() {
        return "mock";
    }

    @Override
    public String answer(String systemPrompt, String question, String kbContext, Map<String, Object> options) {
        if (kbContext != null && !kbContext.isBlank()) {
            return "根据院内健康宣教资料为您整理如下：\n" + kbContext.trim() +
                    "\n\n温馨提示：以上内容仅供健康管理参考，不作诊疗依据；如症状持续、加重或出现明显不适，请及时线下就医或申请人工咨询。";
        }
        return "暂未在院内知识库中检索到与您问题直接相关的资料。建议您补充更具体的情况（如症状持续时间、造口及周围皮肤变化、饮食与排便情况），或申请人工咨询由医护人员进一步答复。\n\n温馨提示：本回答仅供健康管理参考，不作诊疗依据；如出现剧烈腹痛、大出血、晕厥等急症，请立即前往急诊或拨打120。";
    }
}