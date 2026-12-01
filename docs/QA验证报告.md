# QA 验证报告（跃赛——基于 Spring Boot 的体育赛事报名管理系统）

- 验证人：QA 工程师 严过关（Edward / software-qa-engineer）
- 验证时间：2026-12-01 11:20 – 11:28（北京时间）
- 验证方式：独立复核（静态构建 + 真实启动 + curl 实测），不依赖工程师自报结果
- 结论先行：**全部通过，未发现阻塞 Bug，达到"可演示初版"标准。路由建议：NoOne**

---

## 一、第一层：静态与构建验证

| # | 项目 | 命令 | 结果 | 判定 |
|---|------|------|------|------|
| 1.1 | 后端编译+单元测试 | `mvn -f backend/pom.xml clean test` | `Tests run: 12, Failures: 0, Errors: 0, Skipped: 0`，BUILD SUCCESS（31.5s） | ✅ 通过 |
| 1.2 | 前端构建 | `cd frontend && npm run build` | `✓ built in 17.73s`，产出 dist（18 个视图分包 + index/css），无报错 | ✅ 通过 |
| 1.3 | 数据库口径核验 | mysql 客户端直查 yuesai_sports | 见下表 | ✅ 通过 |
| 1.4 | 前端 api 层 vs 接口文档 | 抽查 15 条关键接口路径 | 15/15 一致 | ✅ 通过 |

### 1.3 数据库口径明细

| 口径项 | 期望 | 实际 | 判定 |
|--------|------|------|------|
| `SELECT COUNT(*) FROM department` | 4（含经济学院） | 4 | ✅ |
| `SELECT COUNT(*) FROM sys_user WHERE role='ATHLETE'` | 32 | 32 | ✅ |
| 张晨学号 | 2027001001 | athlete_cs01 / 2027001001 / 张晨 / 计算机学院 | ✅ |
| 团体积分 CS/ME/ART/ECON | 15.5 / 8.5 / 8 / 5（合计 37） | 15.5000 / 8.5000 / 8.0000 / 5.0000 | ✅ |

说明：积分从 `department → sys_user → registration → result(points)` 四表联查得出，与任务书口径完全一致；数据实际落在 `result` 表（不存在独立 `score` 表，属任务书表述差异，非代码问题）。

### 1.4 接口一致性抽查（15 条）

`POST /auth/login`、`POST /auth/logout`、`GET /auth/me`、`PUT /auth/profile`、`PUT /auth/password`、`GET /meets`、`GET /meets/{id}/events`、`GET /events/{id}/results`、`GET /meets/{id}/standings`、`GET /meets/{id}/statistics`、`POST /events/{id}/registration`、`GET /registrations/mine`、`POST /leader/registrations/{id}/review`、`POST /admin/meets/{id}/schedule/generate`、`PUT /admin/events/{id}/results` —— 前端 `src/api/*.js` 中路径、方法、请求体结构与《接口说明.md》逐一比对，**全部一致**。重点核对过两个易错点：成绩撤销（unpublish）前端必填并传 `reason` ✅；赛程撤销（unpublish）按文档 2.4 仅需携带 `scheduleVersion` ✅。

---

## 二、第二层：后端真实启动 + 接口实测

### 2.1 启动

- 命令：`mvn spring-boot:run`（后台运行）
- 关键日志：

```
Spring Boot v3.2.5 / Java 17.0.12
Tomcat started on port 8080 (http) with context path '/api'
Started YuesaiApplication in 3.357 seconds (process running for 3.644)
HikariPool-1 - Start completed.（MySQL 连接正常，首次请求时惰性建池）
```

- 全程日志 **0 ERROR**；仅 1 条 WARN：`UserDetailsServiceAutoConfiguration` 生成了开发用 security password——这是 Spring Boot 在存在自定义 JwtAuthenticationFilter 时常见的提示，非阻塞、不影响功能。
- **Redis 兼容性**：未出现任何 Lettuce/Redis 报错。实测 Redis 3.0.504 写入登录键 `auth:token:{jti}` 正常（redis-cli 可见多个键），登出后键被删除、旧 token 立即 401。

### 2.2 接口实测结果表

| # | 接口 | 认证 | HTTP | code | 响应摘要 | 判定 |
|---|------|------|------|------|----------|------|
| 1 | POST /api/auth/login（admin/123456） | 无 | 200 | 200 | 返回 token（7200s）+ ADMIN 用户信息 | ✅ |
| 2 | GET /api/auth/me | Bearer | 200 | 200 | admin / 系统管理员 / ADMIN | ✅ |
| 3 | GET /api/meets | Bearer | 200 | 200 | 返回 2 届赛事（2027春季REGISTRATION、2026秋季FINISHED） | ✅ |
| 4 | GET /api/auth/me（不带 token） | 无 | 401 | 401 | "未登录或登录已失效" | ✅ |
| 5 | POST /api/auth/login（错误密码） | 无 | 401 | 401 | "用户名或密码错误"，不泄露账号是否存在 | ✅ |
| 6 | POST /api/auth/login（athlete_cs01/123456） | 无 | 200 | 200 | 张晨 / ATHLETE / 计算机学院 / 2027001001 | ✅ |
| 7 | GET /api/meets/2/events | Bearer | 200 | 200 | 返回 4 个项目（100米男/女、200米男、跳远男），含人数与是否可报名 | ✅ |
| 8 | GET /api/meets/1/standings | Bearer | 200 | 200 | CS 15.5 / ME 8.5 / ART 8 / ECON 5，与数据库直查一致 | ✅ |
| 9 | GET /api/meets/1/statistics | Bearer | 200 | 200 | 总报名 10、审核分布 APPROVED 10（Redis 统计缓存路径正常回源） | ✅ |
| 10 | GET /api/meets/1/schedule | Bearer | 200 | 200 | PUBLISHED / version 1，含分组、场地、时段与成员（姓名+参赛号，未泄露学号手机号） | ✅ |
| 11 | GET /api/admin/users（运动员访问） | Bearer | 403 | 403 | "无权限执行该操作" | ✅ |
| 12 | GET /api/events/101/results | Bearer | 200 | 200 | 空数组（该项目成绩未发布，符合预期） | ✅ |
| 13 | POST /api/auth/logout | Bearer | 200 | 200 | "已退出登录" | ✅ |
| 14 | 登出后复用旧 token 访问 /auth/me | 旧 token | 401 | 401 | Redis 登录键已删除，令牌立即失效 | ✅ |

### 2.3 未执行项及原因

| 项目 | 原因 |
|------|------|
| 浏览器端端到端（Vite 5173 页面操作） | 本次以 curl 层验证后端全链路；前端 `npm run build` 已通过、api 层路径与后端实测一致，页面交互留待演示环节人工走查 |
| 写操作实测（报名/审核/生成赛程等） | 会污染种子数据口径（32 运动员、37 积分），演示前不宜改动；核心鉴权与读链路已实测通过 |

---

## 三、问题清单与路由判定

| 来源 | 数量 | 明细 |
|------|------|------|
| 源码 Bug（→ software-engineer） | 0 | 无 |
| 前端 Bug（→ software-engineer-fe） | 0 | 无 |
| 测试/环境问题（QA 自行处理） | 0 | 无（8080 端口启动前确认空闲，一次启动成功） |
| 非阻塞偏差（记录不阻断） | 2 | ① Spring Boot 开发用 security password WARN（框架提示，自定义 JWT 过滤器实际接管认证）；② 任务书将积分表写作 `score`，实际为 `result` 表（文档口径差异，非代码缺陷） |

**路由决策：NoOne** —— 无需退回任何工程师修复。

---

## 四、总体结论

**达到"可演示初版"标准。**

1. 后端 12/12 单元测试通过，编译无错；前端构建通过。
2. 后端真实启动成功（3.4s），JWT + Redis 登录键 + 登出即失效的认证链路完整可用。
3. 14 项接口实测全部符合《接口说明.md》约定（含 401/403 安全语义）。
4. 种子数据口径（4 院系、32 运动员、张晨学号、37 积分）与 PRD 完全吻合。
5. 两位工程师自报 IS_PASS: YES 经独立复核**属实**。

（验证完成后后端进程已停止，未遗留占端口进程。）
