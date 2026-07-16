# 📋 层级日程清单（AI 增强版）

一个 **Spring Boot + HTML** 日程管理工具，以 **年 → 月 → 日 → 事项** 四级层级结构记录日程，支持 AI 目标拆解与 Excel 导入导出。

## ✨ 功能

### 🤖 AI 目标拆解（新增）
- 点击顶部 **「🤖 AI助手」** 打开侧边栏
- 输入目标（如"30天学会Spring Boot"），选择时间范围
- AI 自动拆解为每日可执行任务，适配现有日程结构
- 生成结果按月折叠预览，确认后一键合并到日程
- 每月自动生成任务分配目的说明
- 后端通过 DeepSeek API 驱动（需配置 API Key）

### 🗂️ 四级层级结构
- **年份** → **月份** → **日期** → **事项**，每级均有独立总结

### 📂 Excel 导入导出
- 导入导出格式与旧版完全兼容，旧项目导出的 Excel 可直接导入
- 新增范围选择导出（全部 / 按年 / 按月）
- 导出文件可直接用 Excel 打开

### 💾 文件存储
- 通过 `showDirectoryPicker` API 选择本地文件夹（需 Chrome/Edge）
- 数据以 `schedule_data.xlsx` 保存
- 支持 `Ctrl+S` 快捷键保存

### 📊 实时统计
- 总计 / 待办 / 进行中 / 已完成 / 完成率

## 🚀 使用方法

### 启动后端（必需）
```bash
# 1. 配置 DeepSeek API Key
编辑 src/main/resources/application.properties
将 deepseek.api.key=YOUR_DEEPSEEK_API_KEY 改为真实 Key

# 2. 启动
mvn spring-boot:run
```

### 打开前端
浏览器访问 `http://localhost:8080/`

> ⚠️ 文件夹存储功能需要 **Chrome** 或 **Edge** 浏览器。在不支持的浏览器中可使用「导入 Excel」和「📥 导出 Excel」作为替代。

## 📦 Excel 文件结构

单 Sheet「日程数据」，列定义与旧版完全一致：

| 层级 | 年 | 月 | 日 | 内容 | 时间 | 优先级 | 状态 | 备注 |
|------|---|---|---|------|------|--------|------|------|
| 年总结 | 2026 | | | 年度总结 | | | | |
| 月总结 | 2026 | 6 | | 月度总结 | | | | |
| 日总结 | 2026 | 6 | 15 | 日期总结 | | | | |
| 事项 | 2026 | 6 | 15 | 事项标题 | 09:00 | 高 | 待办 | 备注 |

## 🔧 技术栈

- **后端**：Spring Boot 2.7 + Java 8 + DeepSeek API
- **前端**：纯原生 HTML/CSS/JavaScript
- **Excel**：SheetJS (xlsx) CDN
- **存储**：File System Access API + IndexedDB

## 📄 文件说明

```
list/
├── pom.xml                    # Maven 配置
├── README.md
├── index.html                 # 原始独立前端（可直接浏览器打开）
└── src/main/
    ├── java/com/list/         # Spring Boot 源码
    │   ├── ListApplication.java
    │   ├── config/WebConfig.java
    │   ├── controller/AIController.java
    │   ├── dto/GoalRequest.java
    │   ├── dto/TaskPlanResponse.java
    │   └── service/
    │       ├── AIService.java
    │       └── PromptService.java
    └── resources/
        ├── application.properties
        └── static/index.html  # 增强版前端
```

## ⚡ 快捷键

| 快捷键 | 功能 |
|--------|------|
| `Ctrl+S` | 保存到文件 |
| `Esc` | 关闭编辑模式 |
