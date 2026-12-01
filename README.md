# 项目代码说明

本目录即 Git 仓库根目录。

## 一、项目结构

```
03_项目代码/
├── backend/          # Spring Boot 后端
│   ├── src/main/java/com/example/project/
│   │   ├── controller/   # 请求入口
│   │   ├── service/      # 业务逻辑
│   │   ├── mapper/       # 数据访问接口（MyBatis）
│   │   ├── entity/       # 数据库实体
│   │   ├── dto/          # 数据传输对象
│   │   ├── vo/           # 响应对象
│   │   ├── config/       # 配置类
│   │   └── common/       # 公共响应、异常处理
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── mapper/       # MyBatis XML
│   └── src/test/
├── frontend/         # Vue 前端
│   └── src/{api, views, components, router, stores, assets, utils}
├── database/         # schema.sql（结构）、seed.sql（演示数据）
├── docs/             # 需求、接口、数据库设计、部署说明
├── scripts/          # dev/ 本地启动与数据初始化，test/ 自动化与性能测试
└── deploy/           # nginx.conf、compose.yaml
```

## 二、环境要求

| 组件 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 待填（建议 17+） | Spring Boot 3.x 要求 17 |
| Maven | 待填（或用 mvnw） | Wrapper 存在时无需本地安装 |
| Node.js | 待填（建议 18+） | 前端构建 |
| MySQL | 待填（建议 8.0） | 数据库 |

## 三、安装与启动

> 待代码落地后补全，命令按实际为准。

**1. 初始化数据库**

```bash
mysql -u root -p < database/schema.sql
mysql -u root -p < database/seed.sql
```

**2. 启动后端**

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```

**3. 启动前端**

```bash
cd frontend
npm install
npm run dev
```

**4. 访问地址**

- 前端：待填（Vite 默认 http://localhost:5173）
- 后端：待填（默认 http://localhost:8080）

## 四、演示说明

> 答辩演示建议按「登录 → 核心业务主流程 → 异常与边界 → 管理端统计」四段展开，
> 演示账号与预置数据在此登记。

- 演示账号：待填
- 演示数据：见 `database/seed.sql`
- 演示视频：`../01_流程材料/05_答辩材料/系统演示视频/`

## 五、文档索引

| 文档 | 内容 |
| --- | --- |
| `docs/需求说明.md` | 功能范围、角色、用例、业务规则与验收场景 |
| `docs/系统设计.md` | 总体架构、模块、业务流程、页面与实现边界 |
| `docs/接口说明.md` | 接口清单、请求响应示例 |
| `docs/数据库设计.md` | 表结构、字段说明、ER 关系 |
| `docs/部署说明.md` | 部署拓扑、环境变量、启动排错 |
