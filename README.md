# AI Gateway Backend

这是一个面向生产级别的 AI 大模型网关后端骨架，当前已落地：

- Java 17
- Spring Boot 3.x
- Spring WebFlux
- 多模块 Maven 结构
- 统一聊天接口
- 流式输出接口
- Embedding 接口
- 模型查询接口
- Prompt 查询接口
- 用量查询接口
- 统一异常处理
- 内存版仓储与 Mock 模型适配器

## 当前模块

- `ai-gateway-common`
- `ai-gateway-domain`
- `ai-gateway-application`
- `ai-gateway-infrastructure`
- `ai-gateway-adapter-langchain4j`
- `ai-gateway-worker`
- `ai-gateway-api`

## 文档索引

- [01-architecture.md](docs/01-architecture.md)
- [02-modules.md](docs/02-modules.md)
- [03-database.md](docs/03-database.md)
- [04-interfaces.md](docs/04-interfaces.md)
- [05-deployment.md](docs/05-deployment.md)
- [06-nacos-config.md](docs/06-nacos-config.md)
- [07-frontend-interaction.md](docs/07-frontend-interaction.md)
- [08-multi-system-access.md](docs/08-multi-system-access.md)

## 启动方式

当前工程还处于首版骨架阶段，模型调用与仓储实现使用的是内存实现和 Mock 适配器。

后续接入 MySQL、RocketMQ、Nacos 时，可以在现有分层上替换基础设施实现，而不用改动主流程。

## 已提供接口

- `POST /v1/chat/completions`
- `POST /v1/chat/stream`
- `POST /v1/embeddings`
- `GET /v1/models`
- `GET /v1/models/{modelCode}`
- `GET /v1/usage/statistics`
- `GET /v1/dynamic-config`

## 模型接入模式

当前默认使用 `real` 模式，保证项目配置与生产链路一致。

切换到真实 LangChain4J 接入时，只需要把配置改成：

```yaml
ai:
  gateway:
    langchain4j:
      mode: real
      provider: openai
      api-key: YOUR_API_KEY
      base-url: https://api.openai.com/v1
      chat-model-name: gpt-4o-mini
      embedding-model-name: text-embedding-3-small
```

## MySQL 持久化模式

默认工程采用 `MySQL` 持久化，方便按环境 profile 切换配置。

切换到真实 MySQL 时，使用 `application-dev.yml`、`application-sit.yml`、`application-uat.yml` 或 `application-prod.yml`，并设置：

```yaml
ai:
  gateway:
    persistence:
      mode: mysql
```

同时补上 `spring.datasource.*` 连接信息即可。

初始化数据脚本位于 `sql/mysql-seed.sql`，建议在执行完 `sql/mysql-schema.sql` 后再导入。

## RocketMQ 异步模式

默认工程仍使用 `local` 模式，方便本地不依赖 MQ 也能启动。

切换到 RocketMQ 时，设置：

```yaml
ai:
  gateway:
    mq:
      mode: rocketmq
      audit-topic: ai_gateway_audit_topic
      usage-topic: ai_gateway_usage_topic
      consumer-group: ai_gateway_worker_group
```

API 服务负责发消息，`ai-gateway-worker` 负责消费并落库。

## Nacos 动态配置

当你把运行模式切到 Nacos 后，网关会从 `ai-gateway.json` 读取动态快照：

- 默认路由模型
- 回退模型
- 最大延迟
- 最大成本
- 限流阈值
- 安全拦截词

示例配置：

```yaml
ai:
  gateway:
    dynamic:
      mode: nacos
      data-id: ai-gateway.json
      group: DEFAULT_GROUP
```

你可以通过 `GET /v1/dynamic-config` 查看当前加载到服务内的动态配置。

默认本地配置里已经关闭了 Nacos 发现和配置加载，只有切到 `nacos` profile 才会真正连外部注册中心。

## 下一步建议

1. 接入 `MySQL` 持久化
2. 接入 `RocketMQ` 异步审计与计费
3. 接入 `Nacos` 动态配置
4. 替换 Mock 模型适配器为真实 LangChain4J Provider
