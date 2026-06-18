# Nacos 动态配置样例

当 `ai.gateway.dynamic.mode = nacos` 时，网关会订阅以下配置：

- `dataId`: `ai-gateway.json`
- `group`: `DEFAULT_GROUP`

## 示例内容

```json
{
  "routeDefaultModelCode": "default-chat-model",
  "routeFallbackModelCode": "default-chat-model",
  "promptCode": "default-chat",
  "maxLatencyMs": 3000,
  "maxCost": 1.0,
  "quotaQps": 100,
  "blockedPatterns": [
    "prompt injection",
    "ignore previous instructions",
    "system prompt"
  ],
  "langchain4jMode": "real"
}
```

## 热更新说明

修改并发布这份配置后，网关会自动更新：

- 默认路由模型
- 回退模型
- Prompt code
- 最大延迟
- 最大成本
- 限流阈值
- 安全拦截词

## 建议

- 生产环境先做灰度命名空间
- 配置变更后先观察 `/v1/dynamic-config`
- 路由和安全规则的变更建议配合审计记录

