# 前端控制台报错 — 诊断与修复方案

> 生成日期：2026-07-15 | 项目：层级日程清单（AI 增强版） | 端口：9090

---

## 错误归属总览

| # | 错误 | 来源 | 归属 | 可修复 |
|---|------|------|------|--------|
| 1 | `Unexpected token 'class'` | `aegisInject.3033925e.js` | Codex 浏览器注入 | ❌ |
| 2 | `v[w] is not a function` | `main.7ee886d8.js` | Codex 浏览器注入 | ❌ |
| 3 | `/9090/hybridaction/xxx` 404 | Codex 注入脚本请求 | Codex 浏览器注入 | ❌ |
| 4 | `Permissions policy: unload` | Codex 注入脚本 | Codex 浏览器注入 | ❌ |

> **结论**：以上 4 条错误均来自 Codex 内置浏览器注入的脚本（`aegisInject`、`main.*.js`），**不属于本项目代码**。项目的业务 JS（`index.html` 内 `<script>` 标签）经检查不含 `unload` 监听、不含 `class` 语法（兼容 ES5）、不含 `/hybridaction` 请求。

---

## 逐项分析

### 1. `Uncaught SyntaxError: Unexpected token 'class'`

- **文件**：`aegisInject.3033925e.js:535`
- **归属**：Codex 浏览器埋点注入脚本
- **原因**：Codex 注入的脚本使用 ES6 `class` 语法但未声明 `type="module"`，旧版解析器按 ES5 规则解析时报语法错误
- **实际影响**：对项目页面**无业务影响**。项目 JS 已用 IIFE + `"use strict"` 隔离，独立运行，不依赖 Codex 注入脚本
- **修复方案**：无需处理。属于 Codex 浏览器自身的兼容性问题。如需根除，在**桌面 Chrome/Edge** 中直接打开 `http://localhost:9090/` 即可完全避免

---

### 2. `Uncaught TypeError: v[w] is not a function`

- **文件**：`main.7ee886d8.js:98232`
- **归属**：Codex 浏览器业务主文件（混淆打包）
- **原因**：上述 `class` 语法错误导致 Codex 注入脚本初始化中断，全局函数未注册
- **实际影响**：Codex 侧边栏、工具栏等内置功能可能异常，但**不影响项目日程清单的增删改查、Excel 导入导出、AI 目标拆解**
- **修复方案**：无需处理。项目代码不调用 Codex 注入脚本的任何函数

---

### 3. `/9090/hybridaction/xxx` 资源 404

- **请求来源**：Codex 浏览器注入脚本
- **原因**：Codex 浏览器内置的混合交互层向其期望的后端发起请求，URL 基于当前页面 origin（`http://localhost:9090`）拼接 `/hybridaction/xxx`。我们的 Spring Boot 后端不提供该路径
- **实际影响**：**零影响**。项目后端只暴露 `/api/ai/generate` 和 `/api/ai/health`，Codex 的 404 请求被 Spring Boot 静默拒绝，不消耗业务资源
- **修复方案**：无需处理。若想消除控制台红色告警，可在 Spring Boot 中添加一个空响应拦截：

  ```java
  // WebConfig.java 中追加
  @Override
  public void addInterceptors(InterceptorRegistry registry) {
      registry.addInterceptor(new HandlerInterceptor() {
          @Override
          public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object h) {
              if (req.getRequestURI().startsWith("/hybridaction")) {
                  res.setStatus(204);  // No Content，静默处理
                  return false;
              }
              return true;
          }
      });
  }
  ```

---

### 4. `Permissions policy violation: unload is not allowed`

- **归属**：Codex 浏览器注入脚本
- **原因**：Chrome 新版安全策略禁止 `unload` 事件监听，Codex 注入脚本中使用了 `window.addEventListener('unload', ...)`
- **实际影响**：Codex 内置的页面卸载埋点失效，**不影响**项目日程数据的保存（项目使用 `Ctrl+S` 主动保存 + 文件系统 API）
- **修复方案**：无需处理。经检查项目 `index.html` **不存在**任何 `unload` 监听器，此告警 100% 来自 Codex 注入脚本

---

## 建议操作

| 场景 | 操作 |
|------|------|
| 日常开发使用 | 桌面 Chrome 打开 `http://localhost:9090/`，控制台零报错 |
| 必须在 Codex 内置浏览器使用 | 忽略以上 4 条报错，项目核心功能（日程 CRUD、Excel、AI）完全正常运行 |
| 想彻底消除控制台红色 | 在 Chrome 控制台过滤器中添加 `-aegisInject -main.7ee -hybridaction` 屏蔽外部脚本日志 |
