package com.hospital.stoma.modules.ai;

import com.hospital.stoma.common.ApiResponse;
import com.hospital.stoma.common.PageResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AiController {
    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @GetMapping("/ai/knowledge")
    public ApiResponse<PageResult<Map<String, Object>>> listKnowledge(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(aiService.listKnowledge(query));
    }

    @GetMapping("/ai/knowledge/{id}")
    public ApiResponse<Map<String, Object>> getKnowledge(@PathVariable Long id) {
        return ApiResponse.success(aiService.getKnowledge(id));
    }

    @PostMapping("/ai/knowledge")
    public ApiResponse<Map<String, Object>> createKnowledge(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("知识库文档已创建", aiService.createKnowledge(body));
    }

    @PutMapping("/ai/knowledge/{id}")
    public ApiResponse<Map<String, Object>> updateKnowledge(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("知识库文档已更新", aiService.updateKnowledge(id, body));
    }

    @GetMapping("/ai/prompts")
    public ApiResponse<List<Map<String, Object>>> listPrompts() {
        return ApiResponse.success(aiService.listPrompts());
    }

    @PostMapping("/ai/prompts")
    public ApiResponse<Map<String, Object>> createPrompt(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("提示词模板已创建", aiService.createPrompt(body));
    }

    @PutMapping("/ai/prompts/{id}")
    public ApiResponse<Map<String, Object>> updatePrompt(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("提示词模板已更新", aiService.updatePrompt(id, body));
    }

    @PostMapping("/ai/prompts/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmPrompt(@PathVariable Long id) {
        return ApiResponse.success("提示词模板已确认生效", aiService.confirmPrompt(id));
    }

    @GetMapping("/ai/emergency-keywords")
    public ApiResponse<List<Map<String, Object>>> listKeywords() {
        return ApiResponse.success(aiService.listKeywords());
    }

    @PostMapping("/ai/emergency-keywords")
    public ApiResponse<Map<String, Object>> createKeyword(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("急症关键词已创建", aiService.createKeyword(body));
    }

    @PutMapping("/ai/emergency-keywords/{id}")
    public ApiResponse<Map<String, Object>> updateKeyword(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("急症关键词已更新", aiService.updateKeyword(id, body));
    }

    @PostMapping("/ai/emergency-keywords/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmKeyword(@PathVariable Long id) {
        return ApiResponse.success("急症关键词已确认生效", aiService.confirmKeyword(id));
    }

    @GetMapping("/ai/qa-records")
    public ApiResponse<PageResult<Map<String, Object>>> listQaRecords(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(aiService.listQaRecords(query));
    }

    @PostMapping("/patient/ai/ask")
    public ApiResponse<Map<String, Object>> ask(@RequestBody Map<String, Object> body) {
        return ApiResponse.success(aiService.ask(body));
    }

    @GetMapping("/patient/ai/history")
    public ApiResponse<List<Map<String, Object>>> history(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(aiService.patientHistory(query));
    }
}