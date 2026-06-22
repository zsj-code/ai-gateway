# 多业务系统接入规范

## 1. 目标

当前 AI 网关不是给前端直连模型，而是让多个前端业务系统、多个后端业务系统统一通过同一套网关能力对外调用。

核心能力包括：

- 统一租户隔离
- 统一应用标识
- 统一模型白名单
- 统一路由策略
- 统一限流、配额、审计
- 统一流式与非流式输出
- 统一 Agent 工具调用编排

```mermaid
flowchart LR
  FE1[前端系统 A] --> BE1[业务后端 A]
  FE2[前端系统 B] --> BE2[业务后端 B]
  FE3[前端系统 C] --> BE3[业务后端 C]

  BE1 --> GW[AI 网关]
  BE2 --> GW
  BE3 --> GW

  GW --> P1[模型供应商 1]
  GW --> P2[模型供应商 2]
  GW --> P3[本地模型 / 兼容 API]
```

## 2. 接入方式

建议采用“业务系统后端接网关”的方式，而不是前端直接接网关。

原因：

- `apiSecret` 不暴露给浏览器
- 业务侧可以自行做权限校验、日志、缓存
- 同一个业务后端可以服务多个前端
- 网关负责统一路由、限流、计费、审计

## 3. 身份上下文映射

当前网关对外建议采用请求头传递身份上下文：

- `X-Tenant-Code`：租户编码
- `X-App-Code`：应用编码
- `X-User-Id`：业务用户标识，可选

请求体只保留本次推理内容，不再携带 `tenantId`、`appId`。

一个常见映射关系是：

- 一个租户下有多个应用
- 一个应用只允许访问白名单模型
- 一个应用可以配置多个模型供应商下的模型
- 不同场景可以配置不同的默认模型和兜底模型

## 4. 请求链路

```mermaid
sequenceDiagram
  autonumber
  participant FE as 前端
  participant BE as 业务后端
  participant GW as AI 网关
  participant DB as MySQL
  participant MQ as RocketMQ
  participant LLM as 模型供应商

  FE->>BE: 发起业务请求
  BE->>BE: 业务鉴权 / 参数组装
  BE->>GW: POST /v1/chat/completions
  GW->>GW: 解析租户 / 应用 / 用户上下文
  GW->>GW: 校验白名单 / 限流 / 配额 / 安全
  GW->>DB: 读取租户、应用、模型、路由策略
  GW->>LLM: 按 provider.baseUrl 调用模型
  LLM-->>GW: 返回生成结果
  GW->>MQ: 发送审计 / 计费事件
  MQ->>DB: 落库审计与用量
  GW-->>BE: 返回 ApiResponse
  BE-->>FE: 返回业务结果
```

## 5. 推荐请求头

```http
X-Tenant-Code: demo-tenant
X-App-Code: demo-console
X-User-Id: u1001
Content-Type: application/json
```

说明：

- `X-Tenant-Code` 和 `X-App-Code` 必填
- `X-User-Id` 推荐传；若不传，网关可按 `anonymous` 处理
- 如后续需要鉴权签名，可再叠加 `Authorization`、`X-Timestamp`、`X-Nonce`、`X-Signature`

## 6. 网关校验顺序

建议网关按下面顺序处理请求：

1. 读取 `X-Tenant-Code`
2. 读取 `X-App-Code`
3. 读取可选的 `X-User-Id`
4. 根据租户编码查租户
5. 根据应用编码查应用
6. 校验租户与应用是否匹配
7. 校验应用状态是否启用
8. 校验模型白名单
9. 进入路由、限流、安全、审计、模型调用流程

## 7. 多系统接入示例

### 场景 A：多个前端共用一个业务后端

- 前端 A、B、C 都请求同一个业务后端
- 业务后端统一管理身份头和业务参数
- 业务后端再转发给 AI 网关

### 场景 B：多个独立业务后端接入

- 业务后端 A 对应一个应用
- 业务后端 B 对应一个应用
- 业务后端 C 对应一个应用
- 每个应用可以配置不同的模型白名单和限流参数

### 场景 C：同一业务系统多环境接入

- `dev`、`sit`、`uat`、`prod` 分别使用不同应用
- 避免测试和生产共用凭证
- 避免模型白名单和路由策略互相污染

## 8. 推荐落地顺序

1. 先接入非流式对话
2. 再接入流式输出
3. 再接入系统提示词、用户提示词
4. 再接入持续对话
5. 最后接入 Agent 工具调用

