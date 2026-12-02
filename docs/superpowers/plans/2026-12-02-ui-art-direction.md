# 跃赛 UI Implementation Plan

**Goal:** 落实已确认的现代校园赛事工作台设计。
**Architecture:** 保留 Vue 和 Element Plus，更新共享 token、组件和页面样式；业务接口与权限逻辑不变。
**Tech Stack:** Vue 3 / Element Plus / ECharts / Vite。

- [x] 更新 tokens.css、element-override.css、index.css，统一色彩、字号、层次、表单状态及响应式容器。
- [x] 更新 SideMenu、AppHeader、PageHeader，统一导航并补齐键盘操作和窄屏展开。
- [x] 更新 LoginView、HomeView，加入田径意象与赛事主视觉、角色统计和阶段进度。
- [x] 图表从 CSS token 获取配色；业务页面固定栅格补齐移动端布局。
- [x] 更新 DESIGN.md 和 frontend/AGENTS.md，记录规范与维护入口。
- [x] npm run build；浏览器覆盖登录、三角色和代表性内页，检查 1440/1024/768/390 宽度及交互。

执行：本会话直接实施。视觉改动以构建及浏览器检查验证，不新增镜像实现的单元测试。
