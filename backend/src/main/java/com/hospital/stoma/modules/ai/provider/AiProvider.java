package com.hospital.stoma.modules.ai.provider;

import java.util.Map;

public interface AiProvider {
    String name();

    /**
     * @param systemPrompt 系统提示词
     * @param question     患者问题
     * @param kbContext    已检索到的院内知识库文本（无命中时为空字符串）
     * @param options      温度、maxTokens 等模型参数
     * @return 模型回答文本；失败/超时直接抛出异常由上层降级
     */
    String answer(String systemPrompt, String question, String kbContext, Map<String, Object> options) throws Exception;
}