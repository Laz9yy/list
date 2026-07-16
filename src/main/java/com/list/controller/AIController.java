package com.list.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.list.dto.GoalRequest;
import com.list.service.AIService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/ai")
public class AIController {

    private static final Logger log = LoggerFactory.getLogger(AIController.class);
    private final AIService aiService;
    private final ObjectMapper objectMapper;

    public AIController(AIService aiService, ObjectMapper objectMapper) {
        this.aiService = aiService;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/generate")
    public ResponseEntity<JsonNode> generate(@RequestBody GoalRequest request) {
        if (request.getGoal() == null || request.getGoal().trim().isEmpty()) {
            return ResponseEntity.badRequest().body(errorResponse("目标不能为空"));
        }

        LocalDate startDate, endDate;
        try {
            startDate = request.getStartDate() != null
                    ? LocalDate.parse(request.getStartDate())
                    : LocalDate.now();
            endDate = request.getEndDate() != null
                    ? LocalDate.parse(request.getEndDate())
                    : startDate.plusDays(30);
        } catch (DateTimeParseException e) {
            return ResponseEntity.badRequest().body(errorResponse("日期格式错误，请使用 yyyy-MM-dd 格式"));
        }

        if (endDate.isBefore(startDate)) {
            return ResponseEntity.badRequest().body(errorResponse("结束日期不能早于开始日期"));
        }

        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (totalDays > 365) {
            return ResponseEntity.badRequest().body(errorResponse("目标时间跨度不能超过365天"));
        }

        log.info("Generating plan for goal '{}' from {} to {} ({} days)",
                request.getGoal(), startDate, endDate, totalDays);

        try {
            // 服务端 API Key 格式校验，拦截明显无效的 Key
            if (request.getApiKey() != null && !request.getApiKey().trim().isEmpty()) {
                String key = request.getApiKey().trim()
                        .replaceAll("[^\\x20-\\x7E]", ""); // 剔除不可见字符
                if (key.isEmpty()) {
                    return ResponseEntity.badRequest()
                            .body(errorResponse("API Key不能为空"));
                }
                request.setApiKey(key); // 将净化后的 key 写回请求对象
            }

            // 构建动态 AI 配置（前端传入优先）
            AIService.AIConfig config = new AIService.AIConfig();
            config.apiKey = request.getApiKey();
            config.apiUrl = request.getApiUrl();
            config.model  = request.getModel();

            JsonNode plan = aiService.generateTaskPlan(request.getGoal(), startDate, endDate, config);
            ObjectNode response = objectMapper.createObjectNode();
            response.put("success", true);
            response.put("message", "已为 " + totalDays + " 天生成任务计划");
            response.set("years", plan.get("years"));
            return ResponseEntity.ok(response);

        } catch (AIService.AuthException e) {
            // 上游 API 鉴权失败 → 返回 502 Bad Gateway
            log.warn("Upstream API auth failed: {}", e.getMessage());
            return ResponseEntity.status(502)
                    .body(errorResponse(e.getMessage()));
        } catch (Exception e) {
            log.error("Generation failed", e);
            return ResponseEntity.internalServerError().body(errorResponse("生成失败：" + e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<JsonNode> health() {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("status", "ok");
        response.put("timestamp", System.currentTimeMillis());
        return ResponseEntity.ok(response);
    }

    private JsonNode errorResponse(String message) {
        ObjectNode response = objectMapper.createObjectNode();
        response.put("success", false);
        response.put("message", message);
        return response;
    }
}