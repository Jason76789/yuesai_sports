# QA · 美化一致性审查报告

**审查对象**：跃赛高校田径赛事报名管理系统前端（taste-skill 美化轮次）
**审查日期**：2026-12-02
**审查人**：QA 工程师（Edward）
**审查性质**：只审查与验证，未修改任何前端源码
**结论一句话**：**设计一致性未被破坏，无必须修复项；构建通过，UI 美观度达标；路由判定 = NoOne（全部通过）**

---

## 一、审查范围

### 1.1 改动文件（16 个，逐一审阅）
| 类别 | 文件 |
|---|---|
| 规范文档 | `frontend/DESIGN.md`、`frontend/AGENTS.md`（新增） |
| 全局样式 | `src/assets/styles/tokens.css`、`element-override.css`、`index.css` |
| 入口 | `index.html`（favicon / meta） |
| 图表 | `components/charts/BarChart.vue`、`DoughnutChart.vue` |
| 公共组件 | `components/common/PageHeader.vue`、`AnnouncementDrawer.vue` |
| 布局 | `components/layout/AppHeader.vue`、`AppLayout.vue`、`SideMenu.vue` |
| 页面 | `views/login/LoginView.vue`、`views/home/HomeView.vue`、`views/admin/AdminMeetsView.vue`、`views/event/EventDetailView.vue` |
| 资源 | `public/images/athletics.jpg`、`public/favicon.svg`、`public/images/CREDITS.md`（新增） |

### 1.2 未改动页面（14 个，冲突排查）
`AdminAccountsView`、`AdminAnnouncementsView`、`AdminLogsView`、`AdminResultsView`、`AdminReviewView`、`AdminScheduleView`、`AdminVenuesView`、`LeaderReviewView`、`LeaderStatsView`、`MyRegistrationsView`、`ResultsView`、`ScheduleView`、`ProfileView`、`EventListView`

### 1.3 验证手段
- 静态交叉核对：`DESIGN.md` ↔ `tokens.css` ↔ `element-override.css` ↔ `index.css` ↔ 全部 Vue 文件
- 全站 grep：旧色值、旧 token、旧类名、硬编码色值
- 运行时验证：`npm run build`、`getComputedStyle` 解析图表 token
- UI 实测：playwright-cli，1440×900 与 390×844 双宽度截图 8 张
- 功能冒烟：移动导航展开/收起、用户下拉、公告抽屉

---

## 二、Token / 色值一致性结论

### 2.1 CSS 加载顺序 ✅
`main.js` 导入顺序为 `element-plus/dist/index.css` → `tokens.css` → `element-override.css` → `index.css`。令牌先定义后被引用，`index.css` 的通用类最后由页面 scoped 样式覆盖，层叠顺序正确，无覆盖倒置风险。

### 2.2 旧色值残留检查 ✅ 通过
全站 `src/` grep 旧色值与旧视觉元素，**零命中**：

| 旧值 | 说明 | 结果 |
|---|---|---|
| `#0D4A54` / `#0d4a54` | 旧深青主色 | 0 处 |
| `#F06D22` / `#f06d22` | 旧强调橙 | 0 处 |
| `#4A90A4`、`#eaf3f5`、`#d7e6ea`、`#4a5a6a` | 旧浅青/旧正文色 | 0 处 |
| `rgba(13,74,84,…)`、`linear-gradient(135deg, #0d4a54…)` | 旧渐变/阴影 | 0 处 |

当前 `src/` 内仅有的 2 处硬编码色值均为**中性白**，不构成旧色板残留、也不违反规范：
- `AppHeader.vue:127` — `color: #fff`（深色头像底上的字）
- `DoughnutChart.vue:40` — `borderColor: '#fff'`（环形图扇区描边）

`element-override.css` 中 4 个 `--el-color-primary-light-{3,5,7,8}` 为石墨主色的派生灰阶（`#626a65/#959e98/#cbd1cd/#e0e5e1`），属 Element Plus 必需映射，色相与新主色一致。

### 2.3 变量引用完整性 ✅ 通过
对全站 `var(--x)` 引用（36 个唯一 token）与定义做交叉核对：**所有引用均有定义，无 undefined token**。
- 图表重构后由 `getComputedStyle` 动态读取 `--color-primary / --color-accent / --color-primary-light / --color-chart-4/5/6`，浏览器实测解析为：
  `#252a29 | #34745b | #64756e | #91afa1 | #b8cbc1 | #dce6df` — 全部有效，低饱和石墨/绿系，符合新规范。
- 旧聚合令牌 `--chart-colors` 已移除且无残留引用（`BarChart`/`DoughnutChart` 已同步改为逐项读取）。
- 旧 `--color-text-regular`、`--login-btn-*`、`--el-button-primary-hover-*`、`--el-input-*-border-color` 均已清理，无悬空引用。

### 2.4 已删除/改名类名检查 ✅ 通过
| 旧类名/结构 | 处置 | 残留检查 |
|---|---|---|
| `PageHeader` 的 `.accent-bar`（橙色竖条） | 已删除 | 全站 0 处引用 |
| `element-override.css` 的 `.login-button.el-button--primary`（渐变登录按钮） | 已删除 | `LoginView.vue` 仍用 `.login-button`，但为 **scoped 局部类**（第 94 行，仅设 min-height/border-radius），不依赖已删除的全局规则，无样式丢失 |
| `element-override.css` 的 `.el-button--warning`（旧绿覆盖） | 已删除 | 未改动页面中的 `type="warning"` 按钮回落到 Element Plus 原生语义色 `--el-color-warning: #a86a17`（低饱和琥珀），语义正确，非旧橙 |

### 2.5 令牌定义与 DESIGN.md 一致性 ✅
`tokens.css` 中 `--color-nav #f8f9f8`、`--color-primary #252a29`、`--color-accent #34745b`、`--color-accent-soft #edf4ef`、`--color-divider #e8ebe9`、`--color-text-primary #202623`、`--color-text-muted #747c77` 与 `DESIGN.md` §2 表格**逐项一致**。字号（26/14/13/36px）、间距阶梯（4/8/12/16/20/24/32/40）、布局尺寸（侧栏 224/64、顶栏 64、内容最大宽 1440）均一致。

---

## 三、未改动页面冲突清单

**结论：14 个未改动页面均不引用被删除/改名的 token 或类名，与新设计系统无冲突。**

逐项核对要点：
- 这 14 个页面中的颜色引用全部走令牌：`--color-accent-soft`（`ScheduleView:144`、`LeaderReviewView:166`、`AdminReviewView:155`）、`--color-bg-page`、`--color-text-primary`、`--color-danger`、`--color-accent`、`--color-warning`、`--color-success` 等，**全部仍在 tokens.css 中定义且值已更新**，自动继承新视觉，无需改动。
- 无硬编码旧色值（见 2.2）。
- 无 `.accent-bar`、旧 `--chart-colors` 等已删结构引用。
- `LeaderStatsView:12,15` 的 KPI 数字使用 `style="color:var(--color-warning/success)"`，属语义状态色，与 DESIGN.md §2「绿色仅用于语义状态」一致。
- 未改动页面通过新 `element-override.css` 自动获得浅色表头、细分隔线、14px 表格内容、右对齐分页、弹窗细边框，方向与规范一致。

> 备注（非冲突）：`ScheduleView`、`ResultsView` 等使用 `getComputedStyle` 无关；图表仅在 `LeaderStatsView` 使用，已确认其 token 读取正常。

---

## 四、构建验证

```
$ cd frontend && npm run build
vite v5.4.21 building for production...
✓ 2292 modules transformed.
✓ built in 26.11s
```

**结果：✅ 通过（Exit 0）**。无编译错误、无警告。产出 `dist/index.html`、14 个页面级 CSS chunk、18 个页面级 JS chunk 及入口包。入口 CSS 374.74 kB（gzip 51.13 kB）、入口 JS 1299.58 kB（gzip 422.32 kB）、图表包 1036 kB（gzip 344 kB）——体积偏大但已在 `vite.config.js` 设定 `chunkSizeWarningLimit: 1500`，属既有状况，与本次美化无关。

---

## 五、截图路径清单

全部保存于 `frontend/.playwright-cli/`：

| 文件 | 宽度 | 页面 | 说明 |
|---|---|---|---|
| `qa-login-1440.png` | 1440 | 登录页 | 通栏双区，左摄影右表单 |
| `qa-login-390.png` | 390 | 登录页 | 摄影区隐藏，仅表单 |
| `qa-home-1440.png` | 1440 | 赛事首页（ADMIN） | 侧栏+KPI+公告 |
| `qa-home-390.png` | 390 | 赛事首页（ADMIN） | 折叠侧栏+2列KPI |
| `qa-admin-meets-1440.png` | 1440 | 赛事与项目管理 | 后台表格页空态 |
| `qa-admin-meets-390.png` | 390 | 赛事与项目管理 | 窄屏工具栏换行 |
| `qa-leader-stats-1440.png` | 1440 | 本院统计（LEADER） | 含环形图/柱状图 |
| `qa-menu-expanded-390.png` | 390 | 移动导航展开态 | 抽屉覆盖式侧栏 |

**接口错误说明**：后端未启动，`/api/meets`、`/api/auth/me` 返回 500，页面顶部出现 Element Plus 红色 toast（如 `qa-admin-meets-*.png` 所示）。按审查要求，**记录但不据此判失败**——页面框架、导航、标题、空态均正常渲染。图表因无数据在环形图区显示 ECharts 默认灰色占位环，属空数据默认行为。

---

## 六、UI 美观度评估（分维度打分，满分 10）

| 维度 | 得分 | 评价 | 具体建议 |
|---|---|---|---|
| 视觉氛围 / 品牌一致性 | **9.0** | 浅色低饱和工作台成立；石墨+绿克制成体系；登录页真实田径摄影（降饱和 `.58`/亮度 `.78`）定调准确；无装饰编号、无橙竖条、无大色块 | 保持现状 |
| 排版 / 字体层次 | **8.5** | 26px 标题、14px 正文、36px KPI（tabular-nums）、11–13px 辅助层次清晰；标题去粗（500）+ 负字距，高级感提升明显 | 登录页底部说明 11px、图片署名 10px 略小，可提至 12px 改善可读性 |
| 对齐 / 留白 | **9.0** | 36/48 桌面内边距、24px 卡片间距、细分割线组织信息；`PageHeader` 操作右对齐；首页 KPI 以竖线分隔而非多层卡片，边缘对齐一致 | 无 |
| 组件 / 状态一致性 | **8.5** | 侧栏浅灰白+淡绿选中、按钮保留原生 plain/link/disabled、StatusTag/EmptyState 复用、弹窗圆角与窄屏收窄均到位 | 移动端展开导航抽屉**无遮罩**，右侧内容未压暗，层次略显未完成；建议加半透明 scrim 并可点击关闭 |
| 响应式 | **8.5** | 1440 与 390 均无横向溢出；标题操作换行、KPI 移动端 2 列、登录摄影区隐藏、表格内部滚动策略正确 | 390px 下折叠侧栏占 64px（约 16% 宽），内容区偏窄；可考虑极窄屏改为纯抽屉（默认完全隐藏） |
| 高级感 / 精致度 | **8.5** | 去装饰后靠留白与排版建立秩序，观感专业克制，接近企业后台水准 | 统计页空数据时环形图灰色占位环 + 中心"状态分布"字样略显突兀，可为零数据定制空态替代默认环 |
| **综合** | **8.8** | **美观、专业，"高级感"达标，符合 DESIGN.md 规范意图** | 上述 3 条为可选优化，非阻塞 |

### 功能冒烟（附加）
- ✅ 移动导航按钮在 1440px 正确隐藏（`getComputedStyle = none`），390px 显示并可展开/收起，菜单项点击后自动关闭
- ✅ 用户下拉菜单（`<div>` 改 `<button>` 后）正常展开，含「个人中心 / 退出登录」
- ✅ 通知按钮、公告抽屉入口正常
- ✅ 图表 6 色令牌浏览器端解析正确

---

## 七、路由判定（智能路由）

**Send To: NoOne（全部通过）**

判定依据：
1. **源码 Bug**：无。构建通过；所有交互冒烟正常；无 JS 运行时错误（console 仅 API 500）。
2. **设计一致性是否被破坏**：**否**。旧色值 0 残留、旧类名 0 悬空、token 引用 100% 可解析、14 个未改动页面 0 冲突、图表动态取色正确。
3. **仅视觉可优化**：有 3 条非阻塞建议（移动抽屉遮罩、极小字号、空数据图表占位），均不影响功能与一致性，建议列入后续迭代，不阻断提交。

---

## 八、遗留问题（Known Issues）

| # | 级别 | 描述 | 影响 | 建议 |
|---|---|---|---|---|
| 1 | 低 / 可选 | 移动端展开侧栏无遮罩，右侧内容未压暗 | 层次感略弱，误触内容风险 | 加 `rgba(0,0,0,.32)` scrim，点击关闭 |
| 2 | 低 / 可选 | 登录页署名 10px、注册说明 11px 偏小 | 可读性略降 | 提升至 12px |
| 3 | 低 / 可选 | 统计页无数据时 ECharts 显示默认灰环 | 空态观感突兀 | 定制零数据空态 |
| 4 | 环境 | 后端未启动导致 `/api/meets` 等 500 | 数据区为空/顶部 toast | 非前端问题；联调环境启动后端即恢复 |
| 5 | 既有 | 入口 JS/CSS 与图表包体积偏大 | 首屏体积 | 与本次美化无关，可后续按需拆分 echarts |

---

## 九、审查方法学备注

- 一致性判定采用「静态交叉核对 + 运行时解析验证」双路径，避免只看 diff 遗漏未改动文件的悬空引用。
- UI 评估基于实际浏览器渲染（非源码推断），1440/390 双宽度；接口错误与视觉质量严格分离记录。
- 全程未修改任何前端源码；交付物仅为本报告与 `.playwright-cli/qa-*.png` 截图。
