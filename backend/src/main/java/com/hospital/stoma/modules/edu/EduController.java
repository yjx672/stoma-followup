package com.hospital.stoma.modules.edu;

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
public class EduController {
    private final EduService eduService;

    public EduController(EduService eduService) {
        this.eduService = eduService;
    }

    @GetMapping("/edu/articles")
    public ApiResponse<PageResult<Map<String, Object>>> list(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(eduService.listArticles(query));
    }

    @GetMapping("/edu/articles/{id}")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(eduService.getArticle(id));
    }

    @PostMapping("/edu/articles")
    public ApiResponse<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("宣教文章已创建", eduService.createArticle(body));
    }

    @PutMapping("/edu/articles/{id}")
    public ApiResponse<Map<String, Object>> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("宣教文章已更新", eduService.updateArticle(id, body));
    }

    @PostMapping("/edu/articles/{id}/publish")
    public ApiResponse<Map<String, Object>> publish(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> body) {
        return ApiResponse.success("宣教文章发布状态已更新", eduService.publish(id, body == null ? new java.util.LinkedHashMap<>() : body));
    }

    @PostMapping("/edu/push")
    public ApiResponse<Map<String, Object>> push(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("宣教推送已完成", eduService.push(body));
    }

    @GetMapping("/patient/edu/articles")
    public ApiResponse<List<Map<String, Object>>> patientList(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(eduService.patientList(query));
    }

    @GetMapping("/patient/edu/articles/{id}")
    public ApiResponse<Map<String, Object>> patientDetail(@PathVariable Long id) {
        return ApiResponse.success(eduService.patientDetail(id));
    }
}