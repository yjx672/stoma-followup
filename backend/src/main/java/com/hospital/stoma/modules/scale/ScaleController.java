package com.hospital.stoma.modules.scale;

import com.hospital.stoma.common.ApiResponse;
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
@RequestMapping("/api/scale")
public class ScaleController {
    private final ScaleService scaleService;

    public ScaleController(ScaleService scaleService) {
        this.scaleService = scaleService;
    }

    @GetMapping("/templates")
    public ApiResponse<List<Map<String, Object>>> listTemplates(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(scaleService.listTemplates(query));
    }

    @PostMapping("/templates")
    public ApiResponse<Map<String, Object>> createTemplate(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("随访模板已创建", scaleService.createTemplate(body));
    }

    @PutMapping("/templates/{id}")
    public ApiResponse<Map<String, Object>> updateTemplate(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("随访模板已更新", scaleService.updateTemplate(id, body));
    }

    @PostMapping("/templates/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmTemplate(@PathVariable Long id) {
        return ApiResponse.success("随访模板已确认生效", scaleService.confirmTemplate(id));
    }

    @GetMapping("/scales")
    public ApiResponse<List<Map<String, Object>>> listScales(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(scaleService.listScales(query));
    }

    @PostMapping("/scales")
    public ApiResponse<Map<String, Object>> createScale(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("量表已创建", scaleService.createScale(body));
    }

    @PutMapping("/scales/{id}")
    public ApiResponse<Map<String, Object>> updateScale(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("量表已更新", scaleService.updateScale(id, body));
    }

    @PutMapping("/scales/{id}/items")
    public ApiResponse<Map<String, Object>> saveItems(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("量表题目与选项已保存", scaleService.saveItems(id, body));
    }

    @GetMapping("/scales/{id}/score-rules")
    public ApiResponse<List<Map<String, Object>>> listRules(@PathVariable Long id) {
        return ApiResponse.success(scaleService.listRules(id));
    }

    @PostMapping("/scales/{id}/score-rules")
    public ApiResponse<List<Map<String, Object>>> saveRules(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("评分规则已保存", scaleService.saveRules(id, body));
    }

    @PutMapping("/scales/{id}/score-rules")
    public ApiResponse<List<Map<String, Object>>> updateRule(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return ApiResponse.success("评分规则已更新", scaleService.saveRules(id, body));
    }

    @PostMapping("/scales/{id}/confirm")
    public ApiResponse<Map<String, Object>> confirmScale(@PathVariable Long id) {
        return ApiResponse.success("量表已确认生效", scaleService.confirmScale(id));
    }

    @GetMapping("/scales/{id}/detail")
    public ApiResponse<Map<String, Object>> detail(@PathVariable Long id) {
        return ApiResponse.success(scaleService.detail(id));
    }
}