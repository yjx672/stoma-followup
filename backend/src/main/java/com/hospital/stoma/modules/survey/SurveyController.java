package com.hospital.stoma.modules.survey;

import com.hospital.stoma.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class SurveyController {
    private final SurveyService surveyService;

    public SurveyController(SurveyService surveyService) {
        this.surveyService = surveyService;
    }

    @PostMapping("/survey/push")
    public ApiResponse<Map<String, Object>> push(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("满意度问卷推送完成", surveyService.push(body));
    }

    @GetMapping("/survey/summary")
    public ApiResponse<Map<String, Object>> summary(@RequestParam Map<String, Object> query) {
        return ApiResponse.success(surveyService.summary(query));
    }

    @GetMapping("/patient/survey/pending")
    public ApiResponse<List<Map<String, Object>>> pending() {
        return ApiResponse.success(surveyService.pending());
    }

    @PostMapping("/patient/survey/submit")
    public ApiResponse<Map<String, Object>> submit(@RequestBody Map<String, Object> body) {
        return ApiResponse.success("匿名满意度问卷已提交，感谢您的反馈", surveyService.submit(body));
    }
}