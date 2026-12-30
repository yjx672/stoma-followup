package com.hospital.stoma.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String jwtSecret = "stoma-followup-demo-secret-key-please-change-in-production-2026";
    private int jwtExpireMinutes = 30;
    private int jwtRenewThresholdMinutes = 5;
    private String phoneSalt = "stoma-phone-salt";
    private String aesKey = "stoma-followup-aes-key-change-me";
    private String fileRoot = "./data/files";
    private String publicBaseUrl = "http://localhost:5174";
    private String watermarkText = "仅供健康管理参考，不作诊疗依据";
    private String aiProvider = "mock";
    private String qwenApiKey = "";
    private String qwenModel = "qwen-plus";
    private String qwenBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1";
    private String ollamaBaseUrl = "http://localhost:11434";
    private String ollamaModel = "qwen2.5:7b";
    private int aiTimeoutSeconds = 10;
}