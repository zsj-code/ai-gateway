# 业务系统接入网关（请求头版）

## 1. 接入原则

业务系统调用网关时，不再把 `tenantId`、`appId`、`userId` 放在请求体中，而是统一放到请求头里。

这样做的好处是：

- 请求体更干净，只表达本次业务内容
- 身份上下文从参数里剥离，更适合做统一网关接入
- 后续如果接入签名、Token、会话态，也更容易演进

## 2. 请求头约定

调用聊天接口时，建议携带以下请求头：

```http
X-Tenant-Code: demo-tenant
X-App-Code: demo-console
X-User-Id: u1001
Content-Type: application/json
```

说明：

- `X-Tenant-Code`：租户编码，必填
- `X-App-Code`：应用编码，必填
- `X-User-Id`：业务用户标识，推荐传；如果业务场景不需要，也可以不传，网关会按 `anonymous` 处理
- `Content-Type`：固定使用 `application/json`

如果你们后续还要加鉴权，可以继续叠加：

```http
Authorization: AIGW <apiKey>
X-Timestamp: 1718720000000
X-Nonce: 9f3c2d7a
X-Signature: base64(hmac_sha256(secret, canonical_request))
```

## 3. 聊天接口请求体

### 非流式

`POST /v1/chat/completions`

请求体示例：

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

### 流式

`POST /v1/chat/stream`

请求体与非流式一致，只是建议把 `stream` 设为 `true`：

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

## 4. 响应体

### 非流式响应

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

### 流式响应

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

## 5. 推荐接入方式

1. 业务系统后端在请求头里注入 `X-Tenant-Code`、`X-App-Code`、`X-User-Id`
2. 请求体里仍然只带业务参数，但语义需要拆开：`systemPrompt` 放系统约束，`userPrompt` 放本轮补充指令，`messages` 只放历史对话
3. 业务系统自己维护会话上下文，网关只负责本次推理
4. 如果你们希望“不是每次都手工拼这些头”，可以再做一层业务后端封装，把身份头统一注入
