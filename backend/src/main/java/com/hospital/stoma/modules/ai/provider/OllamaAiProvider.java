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
public class OllamaAiProvider implements AiProvider {
    private final AppProperties props;

    public OllamaAiProvider(AppProperties props) {
        this.props = props;
    }

    @Override
    public String name() {
        return "ollama";
    }

    @Override
    public String answer(String systemPrompt, String question, String kbContext, Map<String, Object> options) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", props.getOllamaModel());
        body.put("stream", false);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", systemPrompt));
        messages.add(Map.of("role", "user", "content", QwenAiProvider.buildUserPrompt(question, kbContext)));
        body.put("messages", messages);
        Map<String, Object> opts = new LinkedHashMap<>();
        if (options != null && options.get("temperature") != null) opts.put("temperature", options.get("temperature"));
        if (options != null && options.get("maxTokens") != null) opts.put("num_predict", options.get("maxTokens"));
        body.put("options", opts);
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(Math.max(2, props.getAiTimeoutSeconds()))).build();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(props.getOllamaBaseUrl() + "/api/chat"))
                .timeout(Duration.ofSeconds(Math.max(2, props.getAiTimeoutSeconds())))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(JsonUtil.toJson(body)))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("Ollama 返回异常状态码：" + response.statusCode());
        }
        Map<String, Object> root = JsonUtil.parseMap(response.body());
        Object message = root.get("message");
        if (message instanceof Map<?, ?> msg && msg.get("content") != null) {
            return String.valueOf(msg.get("content"));
        }
        if (root.get("response") != null) return String.valueOf(root.get("response"));
        throw new IllegalStateException("Ollama 返回内容格式异常");
    }
}