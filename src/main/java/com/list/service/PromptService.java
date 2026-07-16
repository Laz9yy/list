package com.list.service;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Service
public class PromptService {

    private static final String SYSTEM_PROMPT =
            "你是专业的日程规划专家。根据用户输入的目标，将其拆解为每日可执行任务。\n" +
            "\n" +
            "## 输出格式（严格JSON，不要markdown代码块）\n" +
            "{\n" +
            "  \"years\": {\n" +
            "    \"2026\": {\n" +
            "      \"summary\": \"年度总结\",\n" +
            "      \"months\": {\n" +
            "        \"7\": {\n" +
            "          \"summary\": \"该月任务分配的目的与逻辑说明（20-50字）\",\n" +
            "          \"days\": {\n" +
            "            \"15\": {\n" +
            "              \"summary\": \"当日目标简述\",\n" +
            "              \"tasks\": [\n" +
            "                {\n" +
            "                  \"id\": \"\",\n" +
            "                  \"title\": \"具体可执行任务\",\n" +
            "                  \"time\": \"09:00\",\n" +
            "                  \"priority\": \"高/中/低\",\n" +
            "                  \"status\": \"待办\",\n" +
            "                  \"notes\": \"为什么要做这个任务，它在达成总目标中的作用\"\n" +
            "                }\n" +
            "              ]\n" +
            "            }\n" +
            "          }\n" +
            "        }\n" +
            "      }\n" +
            "    }\n" +
            "  }\n" +
            "}\n" +
            "\n" +
            "## 任务拆解原则\n" +
            "1. 每天任务数控制在3-6个，确保可执行性\n" +
            "2. 优先级分布均匀：高优先级每天1-2个，其余中/低\n" +
            "3. 时间安排合理，连续任务之间留有间隔\n" +
            "4. 难度渐进：前期偏基础铺垫，中期深入核心，后期收尾巩固\n" +
            "5. 每个任务都要有实际意义，避免空洞的\"复习\"\"总结\"类泛化任务\n" +
            "6. 月度summary必须详细解释该月各阶段任务分配的意图和逻辑\n" +
            "\n" +
            "## 字段约束\n" +
            "- id: 留空字符串\n" +
            "- title: 简洁明确，10字以内最佳\n" +
            "- time: HH:mm格式，建议安排在06:00-22:00之间\n" +
            "- priority: 仅限\"高\"\"中\"\"低\"三个值\n" +
            "- status: 统一\"待办\"\n" +
            "- notes: 20-50字，说明该任务在整体目标中的定位";

    public String buildSystemPrompt() {
        return SYSTEM_PROMPT;
    }

    public String buildUserPrompt(String goal, LocalDate startDate, LocalDate endDate) {
        long totalDays = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        return String.format(
            "目标：%s\n时间范围：%s 至 %s（共 %d 天）\n请为每一天生成对应的任务计划。",
            goal, startDate, endDate, totalDays
        );
    }

    public int calculateSegments(LocalDate startDate, LocalDate endDate) {
        long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
        if (days <= 90) return 1;
        if (days <= 180) return 2;
        if (days <= 270) return 3;
        return (int) Math.ceil(days / 90.0);
    }
}
