# 整体架构设计

## 1. 设计目标

AI 大模型网关面向生产级场景，核心目标是：

- 统一接入不同模型供应商
- 统一认证、鉴权、限流、配额
- 统一路由、重试、降级、熔断
- 统一 Prompt、工具调用、RAG、流式输出
- 统一日志、审计、指标、追踪
- 统一运营能力，如成本统计、灰度、模型开关

## 2. 推荐技术栈

- Java 17
- Spring Boot 3.x
- Spring WebFlux
- LangChain4J
- MySQL
- Redis
- RocketMQ
- Nacos
- Resilience4j
- Micrometer
- OpenTelemetry
- Prometheus
- Grafana

## 3. 总体架构

```mermaid
flowchart LR
  Client[业务系统 / 前端 / Agent] --> APIGW[AI Gateway API<br/>Spring WebFlux]

  APIGW --> Auth[认证鉴权]
  APIGW --> RL[限流与配额]
  APIGW --> Policy[策略引擎]
  APIGW --> Safety[安全与内容治理]
  APIGW --> Prompt[Prompt 管理]
  APIGW --> Router[模型路由]
  APIGW --> Orchestrator[请求编排]
  APIGW --> Obs[日志 / 指标 / Trace]

  Auth --> MySQL[(MySQL)]
  RL --> Redis[(Redis)]
  Policy --> MySQL
  Prompt --> MySQL
  Router --> Nacos[(Nacos)]
  Safety --> MySQL

  Orchestrator --> LC4J[LangChain4J Adapter]
  LC4J --> OpenAI[OpenAI / Azure OpenAI]
  LC4J --> Claude[Anthropic]
  LC4J --> Qwen[通义 / 百炼]
  LC4J --> Local[本地模型 / vLLM / Ollama]

  Orchestrator --> MQ[RocketMQ]
  MQ --> AuditJob[异步审计任务]
  MQ --> BillingJob[计量与计费任务]
  MQ --> EvalJob[离线评测任务]
  MQ --> NotifyJob[告警通知任务]

  AuditJob --> MySQL
  BillingJob --> MySQL
  EvalJob --> MySQL
  NotifyJob --> Monitor[告警平台]

  Obs --> Prom[Prometheus]
  Obs --> Grafana[Grafana]
  Obs --> OTel[OpenTelemetry]
```

## 4. 请求主链路

```text
请求进入
→ WebFlux API
→ 鉴权
→ 限流/配额
→ 策略路由
→ 安全检查
→ Prompt 组装
→ LangChain4J 调用模型
→ 流式/非流式返回
→ RocketMQ 异步落审计、计费、告警
```

## 5. 生产化要点

- 主链路尽量短
- 审计和计费异步化
- 模型路由可配置、可回滚
- 必须支持 fallback
- WebFlux 内部禁止随意阻塞

