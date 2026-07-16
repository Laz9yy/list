package com.list.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AIService {

    private static final Logger log = LoggerFactory.getLogger(AIService.class);

    private RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final PromptService promptService;

    @Value("${deepseek.api.key}")
    private String apiKey;

    @Value("${deepseek.api.url}")
    private String apiUrl;

    @Value("${deepseek.model}")
    private String model;

    @Value("${deepseek.max-retries:2}")
    private int maxRetries;

    @Value("${deepseek.timeout-seconds:60}")
    private int timeoutSeconds;

    public AIService(ObjectMapper objectMapper, PromptService promptService) {
        this.objectMapper = objectMapper;
        this.promptService = promptService;
        this.restTemplate = new RestTemplate();
    }

    @PostConstruct
    private void configureRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutSeconds * 1000);
        factory.setReadTimeout(timeoutSeconds * 1000);
        restTemplate.setRequestFactory(factory);
    }

    /**
     * 动态 AI 配置（来自前端请求，优先于服务端默认值）
     */
    public static class AIConfig {
        public String apiKey;
        public String apiUrl;
        public String model;
    }

    public JsonNode generateTaskPlan(String goal, LocalDate startDate, LocalDate endDate) {
        return generateTaskPlan(goal, startDate, endDate, null);
    }

    public JsonNode generateTaskPlan(String goal, LocalDate startDate, LocalDate endDate, AIConfig config) {
        int segments = promptService.calculateSegments(startDate, endDate);

        if (segments == 1) {
            return callDeepSeekWithRetry(goal, startDate, endDate, config);
        }

        long totalDays = java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate) + 1;
        int daysPerSegment = (int) Math.ceil((double) totalDays / segments);
        JsonNode merged = objectMapper.createObjectNode();
        ((ObjectNode) merged).set("years", objectMapper.createObjectNode());

        for (int i = 0; i < segments; i++) {
            LocalDate segStart = startDate.plusDays((long) i * daysPerSegment);
            LocalDate segEnd = segStart.plusDays(daysPerSegment - 1);
            if (segEnd.isAfter(endDate)) segEnd = endDate;

            log.info("Generating segment {}/{}: {} to {}", i + 1, segments, segStart, segEnd);
            JsonNode segResult = callDeepSeekWithRetry(goal, segStart, segEnd, config);
            deepMerge(merged, segResult);
        }
        return merged;
    }

    private JsonNode callDeepSeekWithRetry(String goal, LocalDate startDate, LocalDate endDate, AIConfig config) {
        String userPrompt = promptService.buildUserPrompt(goal, startDate, endDate);
        String lastError = null;

        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                String promptToUse = userPrompt;
                if (lastError != null) {
                    promptToUse = "上一次输出的JSON解析失败，错误信息：" + lastError
                            + "\n请严格按照格式重新输出。\n" + userPrompt;
                }

                String response = callDeepSeekApi(promptToUse, config);
                String json = extractJson(response);
                JsonNode result = objectMapper.readTree(json);

                validateStructure(result, startDate, endDate);
                return result;

            } catch (HttpClientErrorException e) {
                // 4xx 客户端错误 — 提取 DeepSeek 响应体中的详细错误信息
                String errorBody = extractErrorBody(e);
                log.error("DeepSeek API client error (attempt {}): HTTP {} - {}",
                        attempt + 1, e.getStatusCode(), errorBody);

                // 401/403 鉴权失败：明确为不可重试错误，直接终止
                if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403) {
                    throw new AuthException("DeepSeek鉴权失败（" + e.getStatusCode() + "）："
                            + errorBody + "\n请检查API Key是否正确、是否已过期");
                }
                lastError = errorBody;

            } catch (HttpServerErrorException e) {
                // 5xx 服务端错误 — 可重试的临时故障
                log.warn("DeepSeek API server error (attempt {}): HTTP {}",
                        attempt + 1, e.getStatusCode());
                lastError = "DeepSeek服务暂时不可用（" + e.getStatusCode() + "）";

            } catch (ResourceAccessException e) {
                // 网络超时/连接失败 — 可重试
                log.warn("DeepSeek API network error (attempt {}): {}", attempt + 1, e.getMessage());
                lastError = "网络连接失败，请检查网络是否可访问外网";

            } catch (JsonProcessingException e) {
                log.warn("JSON parse failed (attempt {}): {}", attempt + 1, e.getMessage());
                lastError = e.getMessage();
            }
        }
        throw new RuntimeException("AI生成失败，已重试" + maxRetries + "次。最后一次错误：" + lastError);
    }

    private String callDeepSeekApi(String userPrompt, AIConfig config) {
        // 优先使用前端传入的配置，为空则 fallback 到服务端 @Value 默认值
        String effectiveKey   = (config != null && config.apiKey != null && !config.apiKey.isEmpty())  ? config.apiKey  : apiKey;
        String effectiveUrl   = (config != null && config.apiUrl != null && !config.apiUrl.isEmpty())  ? config.apiUrl  : apiUrl;
        String effectiveModel = (config != null && config.model  != null && !config.model.isEmpty())   ? config.model   : model;

        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", effectiveModel);

        List<Map<String, String>> messages = new ArrayList<>();

        Map<String, String> systemMsg = new HashMap<>();
        systemMsg.put("role", "system");
        systemMsg.put("content", promptService.buildSystemPrompt());
        messages.add(systemMsg);

        Map<String, String> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", userPrompt);
        messages.add(userMsg);

        requestBody.put("messages", messages);
        requestBody.put("temperature", 0.7);
        requestBody.put("max_tokens", 8192);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(effectiveKey);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

        String response = restTemplate.postForObject(effectiveUrl, entity, String.class);
        if (response == null || response.isEmpty()) {
            throw new RuntimeException("DeepSeek API returned empty response");
        }

        JsonNode root;
        try {
            root = objectMapper.readTree(response);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to parse DeepSeek response: " + e.getMessage());
        }

        return root.path("choices").get(0).path("message").path("content").asText();
    }

    String extractJson(String content) {
        content = content.trim();

        if (content.startsWith("```")) {
            int start = content.indexOf("\n");
            int end = content.lastIndexOf("```");
            if (start >= 0 && end > start) {
                content = content.substring(start + 1, end).trim();
            }
        }

        return content;
    }

    private void validateStructure(JsonNode node, LocalDate startDate, LocalDate endDate) {
        if (!node.has("years") || node.get("years").isEmpty()) {
            throw new RuntimeException("缺少years字段或years为空");
        }
        log.info("Structure validation passed");
    }

    /**
     * 鉴权异常（401/403），Controller 层需返回 502
     */
    public static class AuthException extends RuntimeException {
        public AuthException(String message) {
            super(message);
        }
    }

    /**
     * 从 HttpClientErrorException 的响应体中提取 DeepSeek 真实错误信息。
     * DeepSeek 返回格式示例：
     * {"error":{"message":"Authentication Fails, Your api key: **** is invalid","type":"authentication_error"}}
     */
    private String extractErrorBody(HttpClientErrorException e) {
        try {
            String body = e.getResponseBodyAsString();
            if (body != null && !body.isEmpty()) {
                JsonNode node = objectMapper.readTree(body);
                JsonNode errorNode = node.path("error");
                if (!errorNode.isMissingNode()) {
                    String msg = errorNode.path("message").asText();
                    String type = errorNode.path("type").asText();
                    return (type.isEmpty() ? "" : "[" + type + "] ") + msg;
                }
                return body.length() > 300 ? body.substring(0, 300) + "..." : body;
            }
        } catch (Exception ignored) {
            // 无法解析响应体时，回退到原始异常消息
        }
        return e.getMessage();
    }

    private void deepMerge(JsonNode target, JsonNode source) {
        if (!target.has("years") || !source.has("years")) return;

        ObjectNode targetYears = (ObjectNode) target.get("years");
        JsonNode sourceYears = source.get("years");

        sourceYears.fields().forEachRemaining(entry -> {
            String year = entry.getKey();
            JsonNode srcYear = entry.getValue();

            if (!targetYears.has(year)) {
                targetYears.set(year, srcYear.deepCopy());
            } else {
                ObjectNode targetYear = (ObjectNode) targetYears.get(year);
                JsonNode srcMonths = srcYear.get("months");
                if (srcMonths != null) {
                    if (!targetYear.has("months")) {
                        targetYear.set("months", objectMapper.createObjectNode());
                    }
                    ObjectNode targetMonths = (ObjectNode) targetYear.get("months");
                    srcMonths.fields().forEachRemaining(monthEntry -> {
                        String monthKey = monthEntry.getKey();
                        if (!targetMonths.has(monthKey)) {
                            targetMonths.set(monthKey, monthEntry.getValue().deepCopy());
                        } else {
                            // Merge days for existing months
                            ObjectNode targetMonth = (ObjectNode) targetMonths.get(monthKey);
                            JsonNode srcDays = monthEntry.getValue().get("days");
                            if (srcDays != null) {
                                if (!targetMonth.has("days")) {
                                    targetMonth.set("days", objectMapper.createObjectNode());
                                }
                                ObjectNode targetDays = (ObjectNode) targetMonth.get("days");
                                srcDays.fields().forEachRemaining(dayEntry -> {
                                    if (!targetDays.has(dayEntry.getKey())) {
                                        targetDays.set(dayEntry.getKey(), dayEntry.getValue().deepCopy());
                                    } else {
                                        // Merge tasks for existing days
                                        ObjectNode targetDay = (ObjectNode) targetDays.get(dayEntry.getKey());
                                        JsonNode srcTasks = dayEntry.getValue().get("tasks");
                                        if (srcTasks != null && srcTasks.isArray()) {
                                            if (!targetDay.has("tasks")) {
                                                targetDay.set("tasks", objectMapper.createArrayNode());
                                            }
                                            com.fasterxml.jackson.databind.node.ArrayNode targetTaskArr = (com.fasterxml.jackson.databind.node.ArrayNode) targetDay.get("tasks");
                                            for (JsonNode task : srcTasks) {
                                                targetTaskArr.add(task.deepCopy());
                                            }
                                        }
                                        // Keep target day summary if it exists
                                        if (dayEntry.getValue().has("summary") && !targetDay.has("summary")) {
                                            targetDay.set("summary", dayEntry.getValue().get("summary"));
                                        }
                                    }
                                });
                            }
                            // Keep target month summary if it exists
                            if (monthEntry.getValue().has("summary") && !targetMonth.has("summary")) {
                                targetMonth.set("summary", monthEntry.getValue().get("summary"));
                            }
                        }
                    });
                }
                if (srcYear.has("summary") && !targetYear.has("summary")) {
                    targetYear.set("summary", srcYear.get("summary"));
                }
            }
        });
    }
}