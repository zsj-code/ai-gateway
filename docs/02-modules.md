# 模块拆分设计

## 1. 模块总览

```mermaid
flowchart TB
  subgraph gateway[ai-gateway]
    api[ai-gateway-api]
    app[ai-gateway-application]
    domain[ai-gateway-domain]
    infra[ai-gateway-infrastructure]
    common[ai-gateway-common]
    adapter[ai-gateway-adapter-langchain4j]
    admin[ai-gateway-admin (planned)]
    worker[ai-gateway-worker]
  end

  api --> app
  app --> domain
  app --> infra
  app --> adapter
  infra --> common
  adapter --> common
  admin --> app
  worker --> infra
  worker --> domain
```

## 2. `ai-gateway-api`

对外接口层，负责接收请求和返回结果。

职责：

- 暴露 REST / SSE / WebSocket 接口
- 参数校验
- 请求/响应 DTO
- 全局异常处理
- Header、鉴权信息提取
- WebFlux 路由定义

## 3. `ai-gateway-application`

应用编排层，负责串联完整请求流程。

职责：

- 鉴权调用
- 限流调用
- 策略决策
- Prompt 组装
- 模型调用编排
- 结果后处理
- 异步消息投递
- 事务控制

## 4. `ai-gateway-domain`

领域层，放核心业务模型和规则。

职责：

- 定义领域对象
- 定义领域服务
- 定义业务规则
- 定义仓储接口

## 5. `ai-gateway-infrastructure`

基础设施层，负责和外部系统打交道。

职责：

- MySQL 数据访问
- Redis 访问
- Nacos 配置读取
- RocketMQ 消息发送/消费
- 第三方模型供应商 HTTP 调用
- 文件存储、日志、监控接入

## 6. `ai-gateway-adapter-langchain4j`

LangChain4J 适配层，负责把网关内部请求转换成 LangChain4J 调用。

职责：

- 统一封装 Chat Model
- 统一封装 Embedding Model
- Tool Calling 适配
- RAG 组件适配
- Memory 适配

原则：

- 只做模型能力封装
- 不承担鉴权、计费、限流、审计职责

## 7. `ai-gateway-common`

通用基础模块，放所有模块复用内容。

职责：

- 通用返回体
- 错误码
- 常量
- 枚举
- 工具类
- 通用上下文对象
- 通用异常

## 8. `ai-gateway-admin` (planned)

管理后台模块，给运营、管理员、开发者使用。

职责：

- 租户管理
- 应用管理
- 模型配置管理
- 路由策略管理
- Prompt 管理
- 审计查询
- 账单查询
- 灰度配置

## 9. `ai-gateway-worker`

异步任务模块，专门消费 RocketMQ 消息。

职责：

- 审计落库
- 计费统计
- 日报/月报汇总
- 离线评测
- 告警通知
- 质量分析

## 10. 推荐依赖方向

```text
api -> application -> domain
application -> infrastructure
application -> adapter-langchain4j
infrastructure -> common
adapter-langchain4j -> common
admin -> application
worker -> domain
worker -> infrastructure
```

