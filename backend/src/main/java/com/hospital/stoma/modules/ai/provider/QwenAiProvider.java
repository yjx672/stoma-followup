package com.hospital.stoma.modules.ai.provider;

import com.hospital.stoma.common.Db;
import com.hospital.stoma.common.JsonUtil;
import com.hospital.stoma.config.AppProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class QwenAiProvider implements AiProvider {
    private final AppProperties props;

    public QwenAiProvider(AppProperties props) {
        this.props = props;
    }

    @Override
    public String name() {
        return "qwen";
    }

    @Override
    public String answer(String systemPrompt, String question, String kbContext, Map<String, Object> options) throws Exception {
        if (props.getQwenApiKey() == null || props.getQwenApiKey().isBlank()) {
            throw new IllegalStateException("未配置 QWEN_API_KEY，无法调用通义千问");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getQwenModel());
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", buildUserPrompt(question, kbContext)));
        body.put("messages", messages);
        body.put("temperature", options == null || options.get("temperature") == null ? 0.3 : options.get("temperature"));
        body.put("max_tokens", options == null || options.get("maxTokens") == null ? 600 : options.get("maxTokens"));
        body.put("stream", false);
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(Math.max(2, props.getAiTimeoutSeconds()))).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(props.getQwenBaseUrl() + "/chat/completions"))
                .timeout(Duration.ofSeconds(Math.max(2, props.getAiTimeoutSeconds())))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + props.getQwenApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJson(body)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("通义千问返回异常状态码：" + response.statusCode());
        }
        Map<String, Object> root = JsonUtil.parseMap(response.body());
        Object choices = root.get("choices");
        if (choices instanceof List<?> list && !list.isEmpty() && list.get(0) instanceof Map<?, ?> first) {
            Object message = first.get("message");
            if (message instanceof Map<?, ?> msg && msg.get("content") != null) {
                return String.valueOf(msg.get("content"));
            }
        }
        throw new IllegalStateException("通义千问返回内容格式异常");
    }

    static String buildUserPrompt(String question, String kbContext) {
        StringBuilder sb = new StringBuilder();
        sb.append("患者问题：").append(question == null ? "" : question.trim()).append("\n\n");
        if (kbContext != null && !kbContext.isBlank()) {
            sb.append("院内知识库资料：\n").append(kbContext.trim()).append("\n\n");
            sb.append("请仅依据以上院内知识库资料回答患者问题，不要编造资料外内容；若资料不足以回答，请明确说明并建议申请人工咨询。");
        } else {
            sb.append("院内知识库未检索到直接相关资料。请保守回答，说明暂无明确院内资料，建议申请人工咨询或线下就医，不要编造具体诊疗方案。");
        }
        return sb.toString();
    }
}