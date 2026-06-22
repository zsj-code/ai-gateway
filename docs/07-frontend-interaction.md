# 前端交互图

这份文档描述 AI Gateway 管理前端当前的主要页面和交互方式。  
当前版本不再包含 Prompt 中心相关页面，提示词改为在请求中直接传参。

## 1. 页面划分

```mermaid
flowchart LR
  subgraph FE[Frontend]
    LOGIN[登录 / 环境信息]
    HOME[控制台首页]
    CHAT[对话实验室]
    STREAM[流式对话]
    MODEL[模型 / 路由查看]
    USAGE[用量 / 审计]
    CONFIG[动态配置]
  end

  LOGIN --> HOME
  HOME --> CHAT
  HOME --> STREAM
  HOME --> MODEL
  HOME --> USAGE
  HOME --> CONFIG
```

## 2. 页面职责

- `登录`
  - 输入 `tenantId`、`appId`、`userId`
  - 载入当前网关地址

- `控制台首页`
  - 展示今日请求数、成功率、平均耗时、总成本
  - 展示最近审计记录和最近用量趋势

- `对话实验室`
  - 分开输入历史消息、`systemPrompt`、`userPrompt`、变量、模型编码
  - 调用 `POST /v1/chat/completions`
  - 展示完整回复、token、cost、traceId

- `流式对话`
  - 调用 `POST /v1/chat/stream`
  - 逐段渲染 SSE chunk
  - 展示最终内容和结束状态

- `模型 / 路由查看`
  - 查看 `GET /v1/models`
  - 查看 `GET /v1/models/{modelCode}`
  - 管理端编辑模型时补充 `currencyCode`

- `用量 / 审计`
  - 查看 `GET /v1/usage/statistics`
  - 查看最近请求与结果

- `动态配置`
  - 查看 `GET /v1/dynamic-config`
  - 检查当前路由、限流、敏感词和默认模型

## 3. 对话交互

```mermaid
sequenceDiagram
  autonumber
  participant U as User
  participant FE as Frontend
  participant GW as AI Gateway API
  participant MQ as MQ / Worker
  participant DB as MySQL

  U->>FE: 输入历史消息 / systemPrompt / userPrompt / 变量 / 模型 / 场景
  FE->>FE: 本地校验表单
  FE->>GW: POST /v1/chat/completions
  GW-->>FE: 返回 ApiResponse<ChatResult>
  FE->>FE: 渲染回复 / token / cost / traceId
  GW->>MQ: 发送审计与用量事件
  MQ->>DB: 写入 ai_request_audit
  MQ->>DB: 更新 usage_record
```

## 4. 流式交互

```mermaid
sequenceDiagram
  autonumber
  participant U as User
  participant FE as Frontend
  participant GW as AI Gateway API

  U->>FE: 点击“流式发送”
  FE->>GW: POST /v1/chat/stream
  loop SSE chunks
    GW-->>FE: chunk data
    FE->>FE: 追加到消息窗口
  end
  GW-->>FE: done
  FE->>FE: 标记完成 / 展示 traceId
```

## 5. 交互建议

- 保留环境切换器，避免 dev / sit / uat / prod 混用
- 对话区优先支持 SSE，非流式作为兜底
- 审计和用量页面支持按 `tenantId` / `appId` / `traceId` 筛选
- 聊天请求中 `systemPrompt`、`userPrompt`、`messages` 分开维护，避免重复注入同一轮内容
- 动态配置页面只读展示，修改继续走 Nacos 或管理接口

## 6. 管理后台表单

如果后续继续完善管理端，建议表单字段包含：

- `modelCode`
- `modelName`
- `modelType`
- `providerId`
- `contextWindow`
- `maxOutputTokens`
- `supportsStreaming`
- `supportsTools`
- `supportsEmbeddings`
- `currencyCode`
- `inputTokenPrice`
- `outputTokenPrice`

其中 `currencyCode` 默认选中 `CNY`，用于区分不同模型的计费币种。
