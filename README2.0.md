# 📋 层级日程清单 v2.0 — AI 增强版

> 一个 **Spring Boot + 纯原生 HTML** 的四级层级日程管理工具，集成 DeepSeek AI 实现目标智能拆解与每日任务自动生成。

---

## 目录

- [功能概览](#功能概览)
- [快速开始](#快速开始)
- [项目架构](#项目架构)
- [API 文档](#api-文档)
- [Excel 数据格式](#excel-数据格式)
- [配置说明](#配置说明)
- [浏览器兼容性](#浏览器兼容性)
- [故障排除](#故障排除)
- [开发指南](#开发指南)
- [常见问题](#常见问题)

---

## 功能概览

### 🗂️ 四级层级结构

```
年份 (summary)
 ├── 月份 (summary)
 │    ├── 日期 (summary)
 │    │    └── 事项 (title, time, priority, status, notes)
 │    └── 日期 ...
 └── 月份 ...
```

- 每级均支持独立总结编辑（年/月/日）
- 事项支持 5 个字段：标题、时间、优先级（高/中/低）、状态（待办/进行中/已完成）、备注
- 过期日期事项自动标红提醒

### 🤖 AI 目标拆解（v2.0 新增）

```
┌──────────────┐     ┌─────────────────┐     ┌──────────────┐
│ 用户输入目标  │ ──▶ │ Spring Boot 后端 │ ──▶ │ DeepSeek API │
│ + 时间范围    │     │ PromptEngine     │     │ 结构化 JSON  │
└──────────────┘     └─────────────────┘     └──────┬───────┘
       ▲                                           │
       │         ┌─────────────────┐               │
       └──────── │ 预览 → 确认合并  │ ◀─────────────┘
                 └─────────────────┘
```

- **灵活时间跨度**：支持 7 天短期目标到 365 天长期规划
- **智能拆解原则**：渐进难度、每日 3-6 任务、优先级均匀分布
- **月度说明**：每月自动生成 AI 撰写的任务分配目的与逻辑说明
- **无缝合并**：AI 任务追加入现有日程，不覆盖已有数据
- **超长目标分段**：超过 90 天自动分批次调用 AI，逐段合并

### 📂 Excel 导入导出

| 功能 | 说明 |
|------|------|
| 导入 `.xlsx/.xls` | 自动识别中英文列名，兼容 Excel 日期序列号格式 |
| 导出（全部） | 一键导出所有年/月/日/事项到 Excel |
| 导出（按年） | 选择特定年份导出 |
| 导出（按月） | 选择特定年+月导出 |
| 旧版兼容 | v1.0 导出的 `schedule_data.xlsx` **可直接导入 v2.0** |

### 💾 文件存储

- 通过 Chrome File System Access API 选择本地文件夹
- 数据持久化为 `schedule_data.xlsx`，可直接用 Excel 打开编辑
- 自动保存上次选择的文件夹（IndexedDB 缓存句柄）
- `Ctrl+S` 快捷键 + 未保存更改提示

### 📊 实时统计栏

每个层级实时显示该范围内的事项统计：

```
📋 总计：12 项  ⏳ 待办：5  🔄 进行中：3  ✅ 已完成：4  📊 完成率：33%
```

---

## 快速开始

### 环境要求

| 组件 | 版本要求 | 说明 |
|------|----------|------|
| JDK | 1.8+ | 开发环境为 Temurin 1.8.0_432 |
| Maven | 3.6+ | 项目已内置 `.maven/` 目录 |
| 浏览器 | Chrome / Edge | 文件夹存储需 Chromium 内核 |
| DeepSeek API Key | — | AI 功能必需（[获取地址](https://platform.deepseek.com)） |

### 三步启动

**Step 1 — 配置 API Key**

编辑 `src/main/resources/application.properties`：

```properties
deepseek.api.key=sk-your-api-key-here    # 替换为真实 Key
deepseek.api.url=https://api.deepseek.com/v1/chat/completions
deepseek.model=deepseek-chat
deepseek.max-retries=2
```

**Step 2 — 启动后端**

```bash
cd D:\JavaProject\projects\src\list
mvn spring-boot:run
```

**Step 3 — 打开前端**

浏览器访问 **`http://localhost:9090/`**

> 💡 首次启动 Maven 会自动下载依赖，约需 1-2 分钟。后续启动约 3 秒。

### 不使用 AI 功能？

可以。不配置 API Key 时，日程管理、Excel 导入导出、文件夹存储等全部功能正常工作，仅 AI 目标拆解按钮会报错提示。

---

## 项目架构

```
                       浏览器
                   ┌─────────────┐
                   │  index.html │  纯原生 HTML/CSS/JS
                   │  (50KB)     │  SheetJS CDN
                   └──────┬──────┘
                          │ HTTP :9090
                   ┌──────▼──────┐
                   │ Spring Boot │  2.7.18 / Java 8
                   │  ┌────────┐ │
                   │  │Controller│  /api/ai/generate
                   │  ├────────┤ │  /api/ai/health
                   │  │AIService│  RestTemplate
                   │  ├────────┤ │  重试+分段+JSON校验
                   │  │PromptSvc│  System Prompt 引擎
                   │  └────────┘ │
                   └──────┬──────┘
                          │ HTTPS
                   ┌──────▼──────┐
                   │ DeepSeek API│  deepseek-chat
                   └─────────────┘
```

### 文件结构

```
list/
├── pom.xml                              # Maven 依赖 (Spring Boot 2.7.18)
├── README.md                            # v1.0 原始说明文档
├── README2.0.md                         # 本文档
├── FIX-CONSOLE-ERRORS.md                # 控制台报错诊断
├── index.html                           # v1.0 独立前端（可直接双击打开）
│
├── .maven/                              # 内置 Maven 3.9.6（无需系统安装）
│
└── src/main/
    ├── java/com/list/
    │   ├── ListApplication.java         # Spring Boot 启动类
    │   ├── config/
    │   │   └── WebConfig.java           # CORS + /hybridaction 404 拦截
    │   ├── controller/
    │   │   └── AIController.java        # POST /api/ai/generate, GET /api/ai/health
    │   ├── dto/
    │   │   ├── GoalRequest.java         # 请求体 {goal, startDate, endDate}
    │   │   └── TaskPlanResponse.java    # 响应体嵌套结构
    │   └── service/
    │       ├── AIService.java           # DeepSeek 调用 + JSON 解析 + 重试 + 分段合并
    │       └── PromptService.java       # System Prompt 构建 + Segment 计算
    │
    └── resources/
        ├── application.properties       # 服务配置
        └── static/
            └── index.html               # v2.0 增强版前端（IIFE 隔离 + 事件委托）
```

---

## API 文档

### `POST /api/ai/generate`

根据目标生成结构化任务计划。

**Request**

```json
{
  "goal": "30天学会Spring Boot核心开发",
  "startDate": "2026-07-15",
  "endDate": "2026-08-13"
}
```

| 字段 | 类型 | 必填 | 说明 |
|------|------|------|------|
| `goal` | String | ✅ | 目标描述，自然语言 |
| `startDate` | String | ❌ | 开始日期，默认今天 |
| `endDate` | String | ❌ | 结束日期，默认 30 天后 |

**Response (200)**

```json
{
  "success": true,
  "message": "已为 30 天生成任务计划",
  "years": {
    "2026": {
      "summary": "",
      "months": {
        "7": {
          "summary": "本月聚焦Spring Boot基础环境搭建与核心概念入门...",
          "days": {
            "15": {
              "summary": "环境准备与项目创建",
              "tasks": [
                {
                  "id": "",
                  "title": "安装JDK并配置环境变量",
                  "time": "09:00",
                  "priority": "高",
                  "status": "待办",
                  "notes": "搭建开发环境是后续所有工作的基础"
                }
              ]
            }
          }
        }
      }
    }
  }
}
```

**Response (400/500)**

```json
{ "success": false, "message": "目标不能为空" }
```

**容错机制**

- JSON 解析失败 → 自动重试最多 2 次，带错误信息反馈
- 超过 90 天目标 → 自动按 90 天一段拆分，分段调用后合并
- 超时保护 → 单次 API 调用 60 秒超时

### `GET /api/ai/health`

```json
{ "status": "ok", "timestamp": 1784043349295 }
```

---

## Excel 数据格式

单 Sheet「日程数据」，列定义：

| 层级 | 年 | 月 | 日 | 内容 | 时间 | 优先级 | 状态 | 备注 |
|------|---|---|---|------|------|--------|------|------|
| 年总结 | 2026 | | | 年度总结文字 | | | | |
| 月总结 | 2026 | 7 | | 月度总结文字 [AI] | | | | |
| 日总结 | 2026 | 7 | 15 | 当日目标简述 | | | | |
| 事项 | 2026 | 7 | 15 | 安装JDK | 09:00 | 高 | 待办 | 备注 |

> 📌 空值表示该字段不适用于该层级。`[AI]` 前缀标记为 AI 生成的月度总结。

**导入兼容性**：自动识别中英文列名，支持 Excel 日期序列号格式（5 位数字 → 自动转换）。

---

## 配置说明

`application.properties` 全部配置项：

```properties
# 服务端口（避开 Codex 浏览器的 8080 端口）
server.port=9090

# DeepSeek API 配置
deepseek.api.key=YOUR_DEEPSEEK_API_KEY      # 必填，从 platform.deepseek.com 获取
deepseek.api.url=https://api.deepseek.com/v1/chat/completions
deepseek.model=deepseek-chat                # 可选 deepseek-reasoner
deepseek.max-retries=2                      # JSON 解析失败重试次数
```

---

## 浏览器兼容性

| 功能 | Chrome | Edge | Codex 内置浏览器 | Firefox | Safari |
|------|--------|------|-----------------|---------|--------|
| 文件夹存储 | ✅ | ✅ | ⚠️ 部分支持 | ❌ | ❌ |
| Excel 导入导出 | ✅ | ✅ | ✅ | ✅ | ✅ |
| AI 目标拆解 | ✅ | ✅ | ✅ | ✅ | ✅ |
| 日程 CRUD | ✅ | ✅ | ⚠️ 控制台有注入脚本报错 | ✅ | ✅ |

> ⚠️ Codex 内置浏览器会注入 `aegisInject` / `main.*.js` 等脚本，其 ES6 `class` 语法错误会触发控制台红色告警，但**不影响页面功能**。详见 `FIX-CONSOLE-ERRORS.md`。

---

## 故障排除

### 启动失败

| 现象 | 原因 | 解决 |
|------|------|------|
| `mvn: command not found` | 系统未安装 Maven | 使用项目内置 `.maven\` 目录，或安装 Maven 3.6+ |
| `Connection refused` | 后端未启动 | 检查 `mvn spring-boot:run` 是否成功 |
| `NumberFormatException` | `application.properties` 中有空配置 | 确保所有 `deepseek.*` 字段有值 |
| 端口被占用 | 9090 端口已有进程 | `netstat -ano \| findstr 9090` → 终止占用进程 |

### 前端功能异常

| 现象 | 原因 | 解决 |
|------|------|------|
| AI 助手无反应 | DeepSeek API Key 未配置或无效 | 检查 `application.properties` 中的 Key |
| 选择文件夹无反应 | 浏览器不支持 File System Access API | 换用 Chrome/Edge，或使用导入导出替代 |
| 控制台红色报错 | Codex 浏览器注入脚本问题 | 忽略（不影响项目功能），或换用桌面 Chrome |
| 导入 Excel 失败 | 列名不匹配 | 确保 Excel 列名为 年/月/日/内容/时间/优先级/状态/备注 |

### 服务管理

```bash
# 查看端口占用
netstat -ano | findstr :9090

# 终止服务
taskkill /PID <PID> /F

# 重启服务
mvn spring-boot:run
```

---

## 开发指南

### 修改前端

编辑 `src/main/resources/static/index.html`，保存后刷新浏览器即可生效（Spring Boot 开发模式自动热加载静态资源）。

**代码规范**：

- JS 已在 IIFE 中隔离，新增函数放在 IIFE 内全局作用域
- 静态按钮使用 `data-action="fnName"` 属性 + 事件委托
- 动态生成的 HTML 使用内联 `onclick`（在 IIFE 内可访问）

### 修改后端

编辑对应 Java 文件后重新编译启动：

```bash
mvn compile spring-boot:run
```

### Prompt 调优

核心 Prompt 定义在 `PromptService.java` 的 `SYSTEM_PROMPT` 常量中。修改拆解原则或输出格式时直接编辑该字符串即可。

### 不使用 Spring Boot？

根目录的 `index.html` 是 v1.0 独立前端，不含 AI 功能，无需后端，双击即可在浏览器中使用。

---

## 常见问题

**Q: AI 生成的任务质量不满意？**

A: 编辑 `PromptService.java` 中的 `SYSTEM_PROMPT`，调整拆解原则（如每日任务数、难度曲线等）。

**Q: 能否用其他 AI 模型？**

A: 可以。DeepSeek API 兼容 OpenAI 格式，修改 `application.properties` 中的 `deepseek.api.url` 和 `deepseek.model` 即可切换到其他兼容服务。

**Q: 数据存储在哪里？**

A: 通过「选择文件夹」功能指定的本地目录中的 `schedule_data.xlsx` 文件。也可通过导入导出功能手动管理。

**Q: 多个设备如何同步？**

A: 将 `schedule_data.xlsx` 放入云同步文件夹（如 OneDrive/坚果云），在各设备上选择同一文件夹即可。
