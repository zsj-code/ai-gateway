# 部署架构与时序图

## 1. 部署目标

这套 AI 大模型网关的部署方案，重点关注：

- 高可用
- 可扩展
- 可灰度
- 可观测
- 易回滚
- 支持 WebFlux 流式请求
- 支持 MySQL、RocketMQ、Nacos 的稳定接入

## 2. 推荐部署架构

```mermaid
flowchart TB
  subgraph ingress[接入层]
    LB[负载均衡 / Ingress]
    WAF[WAF / API 网关防护]
  end

  subgraph app[应用层]
    GW1[ai-gateway-1<br/>WebFlux]
    GW2[ai-gateway-2<br/>WebFlux]
    GW3[ai-gateway-3<br/>WebFlux]
    ADMIN[ai-gateway-admin (planned)]
    WORKER[ai-gateway-worker]
  end

  subgraph config[配置与注册]
    NACOS[Nacos<br/>注册中心 / 配置中心]
  end

  subgraph data[数据层]
    MYSQL[(MySQL 主库 / 从库)]
    REDIS[(Redis Cluster)]
    MQ[(RocketMQ Cluster)]
  end

  subgraph obs[观测层]
    PROM[Prometheus]
    GRAF[Grafana]
    OTEL[OpenTelemetry Collector]
    LOG[日志平台]
  end

  subgraph model[模型接入层]
    OAI[OpenAI / Azure OpenAI]
    ANT[Anthropic]
    QWEN[通义 / 百炼]
    LOCAL[本地模型 / vLLM / Ollama]
  end

  LB --> WAF
  WAF --> GW1
  WAF --> GW2
  WAF --> GW3
  WAF --> ADMIN

  GW1 --> NACOS
  GW2 --> NACOS
  GW3 --> NACOS
  ADMIN --> NACOS
  WORKER --> NACOS

  GW1 --> MYSQL
  GW2 --> MYSQL
  GW3 --> MYSQL
  ADMIN --> MYSQL
  WORKER --> MYSQL

  GW1 --> REDIS
  GW2 --> REDIS
  GW3 --> REDIS

  GW1 --> MQ
  GW2 --> MQ
  GW3 --> MQ
  WORKER --> MQ

  GW1 --> OTEL
  GW2 --> OTEL
  GW3 --> OTEL
  ADMIN --> OTEL
  WORKER --> OTEL

  OTEL --> PROM
  OTEL --> LOG
  PROM --> GRAF

  GW1 --> OAI
  GW2 --> OAI
  GW3 --> OAI
  GW1 --> ANT
  GW2 --> ANT
  GW3 --> ANT
  GW1 --> QWEN
  GW2 --> QWEN
  GW3 --> QWEN
  GW1 --> LOCAL
  GW2 --> LOCAL
  GW3 --> LOCAL
```

## 3. 部署说明

### 3.1 网关服务

- 建议至少 2 到 3 个实例起步
- 使用无状态设计，方便水平扩容
- 流式请求建议走独立线程模型或合理的事件循环隔离

### 3.2 管理后台

- 可与网关分开部署
- 低频访问，不需要特别高的实例数
- 建议和主网关共用同一套配置中心与数据库

### 3.3 Worker 异步任务

- 独立部署
- 负责 RocketMQ 消费
- 建议按消息类型拆分线程池或独立消费者组

### 3.4 Nacos

- 作为注册中心和配置中心
- 路由策略、模型开关、限流阈值、灰度规则统一在此管理

### 3.5 MySQL

- 采用主从或高可用架构
- 审计表和统计表建议做分表或分区
- 配置表和业务表分库是后期可选项

### 3.6 Redis

- 主要承载限流、缓存、幂等和短期状态
- 建议采用集群模式

### 3.7 RocketMQ

- 用于异步审计、计费、告警、离线评测
- 主链路只发消息，不做重业务处理

## 4. 关键请求时序图

### 4.1 普通对话请求

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant G as AI Gateway
  participant A as Auth
  participant R as RateLimit
  participant P as Policy
  participant S as Safety
  participant M as Prompt
  participant L as LangChain4J
  participant X as Model Provider
  participant Q as RocketMQ

  C->>G: POST /v1/chat/completions
  G->>A: 校验 API Key / Token
  A-->>G: 认证通过
  G->>R: 检查限流与配额
  R-->>G: 允许通过
  G->>P: 获取路由策略
  P-->>G: 返回目标模型
  G->>S: 输入安全检查
  S-->>G: 通过 / 脱敏结果
  G->>M: 组装 Prompt
  M-->>G: 渲染后的 Prompt
  G->>L: 发起模型调用
  L->>X: 调用供应商模型
  X-->>L: 返回结果
  L-->>G: 模型响应
  G-->>C: 返回结果
  G->>Q: 异步发送审计/计费事件
```

### 4.2 流式对话请求

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant G as AI Gateway
  participant L as LangChain4J
  participant X as Model Provider
  participant Q as RocketMQ

  C->>G: POST /v1/chat/stream
  G->>L: 初始化流式模型调用
  L->>X: 发起流式请求
  X-->>L: chunk 1
  L-->>G: chunk 1
  G-->>C: SSE chunk 1
  X-->>L: chunk 2
  L-->>G: chunk 2
  G-->>C: SSE chunk 2
  X-->>L: done
  L-->>G: 完整响应
  G-->>C: SSE done
  G->>Q: 异步发送审计/计费事件
```

### 4.3 异步审计落库

```mermaid
sequenceDiagram
  autonumber
  participant G as AI Gateway
  participant Q as RocketMQ
  participant W as Worker
  participant DB as MySQL

  G->>Q: 发送审计事件
  Q-->>W: 消费消息
  W->>DB: 写入 ai_request_audit
  W->>DB: 更新 usage_record
  W-->>Q: ack
```

## 5. 部署建议

1. 网关服务前面加统一入口层，便于安全控制
2. 流式接口建议单独压测和限流
3. RocketMQ 消费端要做幂等
4. 审计与计费一定异步化
5. Nacos 配置变更要支持灰度

## 6. 后续可扩展项

- 多地域部署
- 多活模型供应商
- 模型健康探测
- 自动切流
- 成本异常自动降级

