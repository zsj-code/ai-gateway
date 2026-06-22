# 业务系统接入 AI 网关设计

## 1. 接入目标

业务系统不直接对接模型供应商，而是统一通过 AI 网关完成：

- 租户隔离
- 应用隔离
- 模型路由
- 限流和配额
- 审计和计费
- 流式与非流式输出

## 2. 接入约定

业务系统后端调用网关时，建议携带以下请求头：

```http
X-Tenant-Code: demo-tenant
X-App-Code: demo-console
X-User-Id: u1001
Content-Type: application/json
```

说明：

- `X-Tenant-Code`：租户编码，必填
- `X-App-Code`：应用编码，必填
- `X-User-Id`：业务用户标识，可选
- 请求体中不再传 `tenantId`、`appId`

如果后续需要加签名鉴权，可以继续扩展：

```http
Authorization: AIGW <apiKey>
X-Timestamp: 1718720000000
X-Nonce: 9f3c2d7a
X-Signature: base64(hmac_sha256(secret, canonical_request))
```

## 3. 请求体结构

### 3.1 非流式对话

`POST /v1/chat/completions`

```json
{
  "scene": "chat",
  "modelCode": "deepseek-v4-flash",
  "systemPrompt": "你是一个专业的业务助手，请用中文回答。",
  "userPrompt": "请结合用户问题给出简洁建议。",
  "messages": [
    { "role": "assistant", "content": "当然可以，请先告诉我产品定位。" },
    { "role": "user", "content": "帮我写一段 AI 网关的产品介绍，突出多模型路由和统一审计能力。" }
  ],
  "variables": {
    "productName": "AI 网关"
  },
  "stream": false,
  "maxCost": 1.5,
  "maxLatencyMs": 5000
}
```

### 3.2 流式对话

`POST /v1/chat/stream`

```json
{
  "scene": "chat",
  "modelCode": "deepseek-v4-flash",
  "systemPrompt": "你是一个专业的业务助手，请用中文回答。",
  "userPrompt": "请结合用户问题给出简洁建议。",
  "messages": [
    { "role": "assistant", "content": "当然可以，请先告诉我产品定位。" },
    { "role": "user", "content": "帮我写一段 AI 网关的产品介绍，突出多模型路由和统一审计能力。" }
  ],
  "stream": true
}
```

### 3.3 向量化

`POST /v1/embeddings`

```json
{
  "modelCode": "text-embedding-3-large",
  "texts": [
    "第一段文本",
    "第二段文本"
  ]
}
```

## 4. 响应体

### 4.1 非流式响应

网关返回统一包装：

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "requestId": "c8d2f1f39e7f4e5ab3d4f2a7d4f3d001",
    "traceId": "d2a8a1b8c6e74f1d9e1e5f4f8a000001",
    "modelCode": "deepseek-v4-flash",
    "content": "生成的最终回答",
    "promptTokens": 123,
    "completionTokens": 456,
    "totalTokens": 579,
    "cost": 0.0321
  }
}
```

### 4.2 流式响应

流式接口返回 `text/event-stream`，每个 chunk 对应一个增量：

```json
{
  "requestId": "c8d2f1f39e7f4e5ab3d4f2a7d4f3d001",
  "traceId": "d2a8a1b8c6e74f1d9e1e5f4f8a000001",
  "delta": "增量内容",
  "done": false
}
```

结束时会返回：

```json
{
  "requestId": "c8d2f1f39e7f4e5ab3d4f2a7d4f3d001",
  "traceId": "d2a8a1b8c6e74f1d9e1e5f4f8a000001",
  "delta": "",
  "done": true
}
```

### 4.3 向量化响应

```json
{
  "code": 0,
  "message": "ok",
  "data": {
    "requestId": "req-001",
    "traceId": "trace-001",
    "modelCode": "text-embedding-3-large",
    "vectors": [
      [0.12, 0.34, 0.56],
      [0.22, 0.18, 0.91]
    ]
  }
}
```

## 5. 推荐接入方式

1. 业务系统后端负责注入请求头
2. 请求体中的 `systemPrompt` 用于放系统级约束，`userPrompt` 用于放本轮用户意图补充，`messages` 只保留历史对话消息
3. 业务系统自己维护会话上下文，网关只处理本次推理
4. 如果业务系统不想每次都手工拼请求头，可以再封装一层统一 SDK 或后端代理

## 6. 持续对话建议

持续对话时，建议业务系统自己保存上下文，然后每次调用网关时拼接：

- 历史 `messages`
- 当前输入
- 当前轮需要使用的 `systemPrompt`、`userPrompt`

约定建议：
- `systemPrompt`：系统角色、回复风格、输出约束
- `userPrompt`：本轮用户补充指令或当前问题摘要
- `messages`：历史多轮消息，不再重复塞入 `system` / `userPrompt` 的同内容

网关负责本次请求的路由和推理，不强制维护长会话状态。
