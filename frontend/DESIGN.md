# DESIGN — 跃赛 · 高校田径赛事报名管理系统

> awesome-design-md 格式｜本项目**唯一视觉事实来源**。所有页面样式必须引用本文 token，
> Element Plus 主题覆盖集中在 `src/assets/styles/element-override.css`，页面不写散落颜色字面量。
> galaxy（uiverse-io/galaxy）仅作样式元素参考，摘取范围见 Principles。

---

## Overview

深青（#0D4A54）+ 强调橙（#F06D22）的赛事管理系统视觉语言：深青承担品牌、侧栏与主操作，
强调橙负责当前态、关键动作与「本人参赛」标记，页面背景用极浅青灰（#F2F6F8）保证长时间浏览舒适。
全站三角色共用一套 AppLayout 外壳（侧栏 220px 可折叠 + 顶栏 64px + 内容区自适应），
页面级组件只用 Element Plus 一套样式来源。

---

## Tokens

### Color

| Token | 值 | 用途 |
| --- | --- | --- |
| `color.primary` | `#0D4A54` | 侧边栏底色、品牌区、主按钮、深色头部 |
| `color.primary.light` | `#4A90A4` | 浅色主色、图表次色 |
| `color.accent` | `#F06D22` | 菜单高亮、主按钮强调、页面标题竖条、「本人参赛」标记 |
| `color.accent.soft` | `#FDE9DC` | 橙色浅底（状态胶囊/标记背景） |
| `color.bg.page` | `#F2F6F8` | 页面背景 |
| `color.bg.card` | `#FFFFFF` | 卡片/表格容器 |
| `color.divider` | `#E4EDF1` | 顶栏底线、分隔线 |
| `color.text.primary` | `#1F2D3D` | 正文/标题 |
| `color.text.muted` | `#8492A6` | 13px 说明文字 |
| `color.success` | `#67C23A` | APPROVED / 已发布 |
| `color.warning` | `#E6A23C` | PENDING_LEADER / 草稿 |
| `color.info` | `#409EFF` | PENDING_ADMIN |
| `color.danger` | `#F56C6C` | REJECTED / FOUL |
| `color.neutral` | `#909399` | WITHDRAWN / 停用 |

### Typography

| Token | 值 |
| --- | --- |
| `font.family` | Element Plus 默认中文字体栈（不引入第三方字体） |
| `font.size.title` | `22px / 700`（页面标题） |
| `font.size.body` | `14px / 400` |
| `font.size.helper` | `13px / 400`（`color.text.muted`） |
| `font.size.kpi` | `28px / 700`（KPI 数字） |

### Spacing / Radius / Shadow

| Token | 值 |
| --- | --- |
| `space.scale` | `4 / 8 / 12 / 16 / 20 / 24 / 32 px` |
| `radius.base` | `8px`（菜单项、卡片；覆盖 `--el-border-radius-base`） |
| `radius.small` | `4px`（标签、小按钮） |
| `shadow.card` | `0 2px 12px rgba(13,74,84,0.08)` |
| `sidebar.width` | `220px`（可折叠至 `64px`，仅图标） |
| `header.height` | `64px` |

---

## Components

### PageHeader
4px 橙色竖条 + 22px 粗体标题 + 13px 灰色说明，全部内页统一。

### StatusTag
按状态色映射渲染色签；草稿赛事状态为**非交互浅色胶囊**，不做按钮观感。

### SideMenu
三角色共用外壳；菜单配置化数组按角色生成；分组标题可点击折叠（箭头，默认全展开），
每项独立语义图标（Element Plus Icons），当前项橙色高亮 + 8px 圆角，折叠态写 `localStorage`。

### AppHeader
赛事名 + 业务状态 + 比赛日期 + 通知 + 头像 + `姓名（角色）` 标签（领队附院系名，管理员为「系统管理员」）。

### ConfirmButton
关键危险操作（开始比赛 / 发布 / 撤销发布）统一二次确认。

### 图表
ECharts 顺序配色 `['#0D4A54','#F06D22','#4A90A4','#7FB3C0','#A8D0DA','#E4EDF1']`；
BarChart / DoughnutChart 两个封装组件复用该配色。

---

## Layout

- 全屏登录：左侧深青品牌区 + 右侧登录卡，底部提示「账号由管理员统一分配，暂不开放自主注册」。
- 内页：`AppLayout` = `SideMenu(220px↔64px)` + 主列（`AppHeader(64px)` + 内容区滚动）。
- 表格：Element Plus `el-table`，斑马纹关闭，行 hover 浅青底，操作列右对齐，分页条右下。
- 页面内容统一 `.page-content` 内边距 20px 24px；卡片 `.app-card`；KPI `.kpi-card`。

### 三角色菜单分组（PRD 第五章）

| 角色 | 分组 |
| --- | --- |
| 管理员 | 通用视图：赛事首页 / 赛程查询 / 成绩与积分 / 个人中心；赛事管理：赛事与项目管理 / 场地与时段 / 报名复核 / 赛程管理 / 成绩管理 / 账号与院系 / 公告与统计 / 操作日志 |
| 运动员 | 赛事浏览：赛事首页 / 项目列表 / 赛程查询 / 成绩与积分；报名事务：我的报名 / 个人中心 |
| 领队 | 赛事浏览：赛事首页 / 赛程查询 / 成绩与积分；审核事务：本院报名审核 / 本院统计 / 个人中心 |

> 项目详情 `/events/:id` 为子路由，不占菜单项，高亮「项目列表」。

---

## Principles

1. **单一样式来源**：同类组件全站只用 Element Plus 一套；galaxy 只做视觉增强，不改组件行为，不引入 Tailwind 写法。
2. **galaxy 摘取范围**（§9.5，仅 4 类，已登记）：
   - 登录按钮：`--login-btn-bg: #0D4A54` / `--login-btn-hover: #0A3A42`，渐变 `linear-gradient(135deg,#0D4A54,#116070)`，8px 圆角；落地 `element-override.css` + `LoginView.vue`。
   - 主按钮 hover：`--el-button-primary-hover-bg: #116070` / `--el-button-primary-hover-border-color: #116070`，`transition: all .2s ease`；落地 `element-override.css`。
   - 卡片阴影：`--shadow-card: 0 2px 12px rgba(13,74,84,0.08)` / `--shadow-card-hover: 0 6px 20px rgba(13,74,84,0.14)`，覆盖 `.el-card`；落地 `tokens.css`。
   - 输入框聚焦：`--el-input-focus-border-color: #0D4A54` / `--el-input-hover-border-color: #4A90A4`，`box-shadow: 0 0 0 2px rgba(13,74,84,.12)`；落地 `element-override.css`。
   除上述 4 类外不摘取其他 galaxy 元素；不引入其构建链、不写 Tailwind 类、不改 Element Plus 行为。
3. **纠偏优先**：以《修改意见》为准——复核/审核单选+仅驳回原因必填+单一提交按钮；
   场地「停用/启用」非删除；成绩管理项目下拉；账号管理员院系「—」并补齐字段；
   赛程表头「参赛号」；首页按角色动态卡片；登录底部注册提示。
4. **数据不可信**：角色/院系/权限仅用于展示控制，可信判定全部由后端基于数据库完成。
5. **成绩直显**：成绩与积分以后端字符串原样展示，前端不做浮点运算。
