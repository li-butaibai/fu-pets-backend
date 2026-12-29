# fu-pets-backend

宠物平台后端服务。基于 **Spring Boot 4.2.1** + **Java 21** + **MySQL 8.4**，采用**六边形架构（Hexagonal Architecture）**，内置 Todo 示例 CRUD、Flyway 迁移、OpenAPI 文档与 Docker 支持。

## 技术栈

| 类别 | 选型 |
|------|------|
| 语言 / 运行时 | Java 21 |
| 框架 | Spring Boot 4.2.1 |
| 构建 | Maven |
| 数据库 | MySQL 8.4（Flyway 迁移 + Spring Data JPA） |
| API | REST + springdoc-openapi（Swagger UI） |
| 可观测 | Spring Boot Actuator |
| 测试 | JUnit 5 + MockMvc（H2 内存库测试 profile） |
| 容器 | Dockerfile + Docker Compose |

## 前置条件

- JDK 21
- Docker（用于本地启动 MySQL；也可用本机 MySQL）
- Maven（可选，项目自带 `./mvnw` 包装器）

## 快速开始

### 1. 启动数据库

```bash
docker compose up -d mysql
```

> 项目启用了 `spring-boot-docker-compose`，直接运行应用时也会自动拉起 MySQL 并在退出时停止。

### 2. 运行应用

```bash
./mvnw spring-boot:run
```

应用默认监听 `8080` 端口。

### 3. 运行测试

```bash
./mvnw test
```

> 测试使用 `test` profile，基于 H2 内存库 + Flyway，无需 Docker。

## API 示例

```bash
# 健康检查
curl -s localhost:8080/actuator/health

# 创建 Todo
curl -s -X POST localhost:8080/api/todos \
  -H 'Content-Type: application/json' \
  -d '{"title":"Ship skill","completed":false}'

# 查询全部
curl -s localhost:8080/api/todos

# 查询单个
curl -s localhost:8080/api/todos/1

# 更新
curl -s -X PUT localhost:8080/api/todos/1 \
  -H 'Content-Type: application/json' \
  -d '{"title":"Ship skill (done)","completed":true}'

# 删除
curl -s -X DELETE localhost:8080/api/todos/1
```

## 端点一览

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/todos` | 查询全部 |
| GET | `/api/todos/{id}` | 查询单个 |
| POST | `/api/todos` | 创建（201） |
| PUT | `/api/todos/{id}` | 更新 |
| DELETE | `/api/todos/{id}` | 删除（204） |

校验规则：`title` 非空且 ≤ 200 字符。

## 接口文档 & 可观测

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI JSON: <http://localhost:8080/v3/api-docs>
- Actuator: `/actuator/health`、`/actuator/info`

## 架构

六边形架构（端口 / 适配器）：

```
com.fu.pets.social
├── FuPetsBackendApplication.java     # 入口（组件扫描根）
├── config/                           # SecurityConfig / OpenApiConfig / WebConfig
├── identity/                         # 账号鉴权上下文（feature-first 六边形：adapter.in/out + application + domain）
├── todo/                             # 示例（feature-first 六边形）
├── file/                             # 文件上传
├── presentation/                     # 所有 Controller + DTO（layer-first）
├── application/                      # 按 module 分包：UseCase + port.in/out
├── domain/                           # 按 module 分包：聚合/实体/值对象
├── infrastructure/                   # 按 module 分包：JPA 实体 + Repository 实现
└── common/                           # 共享内核：枚举 / 错误码 / 图片上传
```

依赖方向：`adapter → application → domain`，领域层不依赖任何框架。

## 数据库迁移

Flyway 迁移脚本位于 `src/main/resources/db/migration/`，启动时自动执行。

## 配置

- 主配置：`src/main/resources/application.yml`（MySQL，dev 占位凭据 `app`/`app`）
- 测试配置：`src/test/resources/application-test.yml`（H2 内存库）
- 可通过环境变量覆盖，如 `SPRING_DATASOURCE_URL`、`SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD`

## 容器化部署

```bash
# 构建镜像
docker build -t fu-pets-backend .

# 运行（需先启动 MySQL，并通过环境变量指向数据库）
docker run -p 8080:8080 \
  -e SPRING_DATASOURCE_URL=jdbc:mysql://host.docker.internal:3306/fu_pets_backend \
  -e SPRING_DATASOURCE_USERNAME=app \
  -e SPRING_DATASOURCE_PASSWORD=app \
  fu-pets-backend
```
