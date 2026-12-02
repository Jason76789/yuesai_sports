# 前端维护约定

所有 UI 修改前先阅读本目录 DESIGN.md，并遵守其设计令牌、组件、状态与响应式规则。

- 颜色及通用尺寸优先放入 src/assets/styles/tokens.css。
- Element Plus 主题映射集中在 element-override.css；不要给所有 primary 按钮强制背景，保留 plain/link/disabled/loading 行为。
- 复用 AppLayout、PageHeader、StatusTag、EmptyState 和图表封装。
- 修改公共样式后运行 npm run build，并检查登录、三种角色、表格和弹窗的宽窄屏。
- UI 改动保留既有 API、权限与业务状态语义。模拟数据只能用于浏览器验证，不写入生产页面。
