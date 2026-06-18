# 核心接口设计

## 1. 接口分层

建议将接口分为 5 层：

1. API 层接口
2. 应用编排层接口
3. 领域层接口
4. 基础设施适配接口
5. 异步任务接口

## 2. API 层接口

### `ChatController`

```text
POST /v1/chat/completions
POST /v1/chat/stream
```

### `EmbeddingController`

```text
POST /v1/embeddings
```

### `ModelController`

```text
GET /v1/models
GET /v1/models/{modelCode}
```

### `PromptController`

```text
GET /v1/prompts
POST /v1/prompts
POST /v1/prompts/{promptCode}/publish
```

### `UsageController`

```text
GET /v1/usage
GET /v1/usage/statistics
```

## 3. 应用编排层接口

### `AiGatewayAppService`

```java
public interface AiGatewayAppService {
    ChatResult chat(ChatCommand command);
    Flux<ChatChunk> streamChat(ChatCommand command);
    EmbeddingResult embed(EmbeddingCommand command);
}
```

### `ChatAppService`

```java
public interface ChatAppService {
    ChatResult execute(ChatCommand command);
    Flux<ChatChunk> executeStream(ChatCommand command);
}
```

### `RoutingAppService`

```java
public interface RoutingAppService {
    RoutedModel route(RouteContext context);
}
```

### `PromptAppService`

```java
public interface PromptAppService {
    RenderedPrompt render(PromptRenderCommand command);
}
```

### `SafetyAppService`

```java
public interface SafetyAppService {
    SafetyDecision inspectInput(SafetyCheckCommand command);
    SafetyDecision inspectOutput(SafetyCheckCommand command);
}
```

### `BillingAppService`

```java
public interface BillingAppService {
    void recordUsage(UsageCommand command);
    void recordCost(CostCommand command);
}
```

### `AuditAppService`

```java
public interface AuditAppService {
    void publishAudit(AuditCommand command);
}
```

## 4. 领域层仓储接口

### `TenantRepository`

```java
public interface TenantRepository {
    Optional<Tenant> findById(Long id);
    Optional<Tenant> findByCode(String tenantCode);
    Tenant save(Tenant tenant);
}
```

### `AppRepository`

```java
public interface AppRepository {
    Optional<App> findById(Long id);
    Optional<App> findByApiKey(String apiKeyHash);
    List<App> findByTenantId(Long tenantId);
}
```

### `ModelRepository`

```java
public interface ModelRepository {
    Optional<Model> findByCode(String modelCode);
    List<Model> findEnabledByProviderCode(String providerCode);
    List<Model> findAvailableByScene(String scene);
}
```

### `RoutePolicyRepository`

```java
public interface RoutePolicyRepository {
    Optional<RoutePolicy> findActiveByTenantAndScene(Long tenantId, String scene);
    List<RoutePolicy> findByTenantId(Long tenantId);
}
```

### `PromptTemplateRepository`

```java
public interface PromptTemplateRepository {
    Optional<PromptTemplate> findLatestByTenantAndCode(Long tenantId, String promptCode);
    List<PromptTemplate> findVersions(Long tenantId, String promptCode);
}
```

### `UsageRecordRepository`

```java
public interface UsageRecordRepository {
    void upsertDailyUsage(UsageRecord usageRecord);
    Optional<UsageRecord> findByStatDate(Long tenantId, Long appId, String modelCode, LocalDate statDate);
}
```

## 5. 领域服务接口

### `ModelRouteDomainService`

```java
public interface ModelRouteDomainService {
    RoutedModel chooseModel(RouteContext context);
    RoutedModel fallback(RouteContext context, Throwable cause);
}
```

### `QuotaDomainService`

```java
public interface QuotaDomainService {
    QuotaDecision check(QuotaContext context);
    void consume(QuotaConsumeCommand command);
}
```

### `PromptRenderDomainService`

```java
public interface PromptRenderDomainService {
    RenderedPrompt render(PromptTemplate template, Map<String, Object> variables);
}
```

### `SafetyDomainService`

```java
public interface SafetyDomainService {
    SafetyDecision evaluateInput(String input, SafetyContext context);
    SafetyDecision evaluateOutput(String output, SafetyContext context);
}
```

### `CostDomainService`

```java
public interface CostDomainService {
    BigDecimal calculateCost(CostContext context);
}
```

## 6. 基础设施适配接口

### `ModelClient`

```java
public interface ModelClient {
    ChatResponse chat(ChatRequest request);
    Flux<ChatChunk> stream(ChatRequest request);
    EmbeddingResponse embed(EmbeddingRequest request);
}
```

### `LangChain4jAdapter`

```java
public interface LangChain4jAdapter {
    ChatResponse chat(ChatRequest request);
    Flux<ChatChunk> stream(ChatRequest request);
    EmbeddingResponse embed(EmbeddingRequest request);
}
```

### `EventPublisher`

```java
public interface EventPublisher {
    void publish(AuditEvent event);
    void publish(BillingEvent event);
    void publish(AlertEvent event);
}
```

### `EventConsumer`

```java
public interface EventConsumer<T> {
    void consume(T event);
}
```

### `ConfigService`

```java
public interface ConfigService {
    <T> T getValue(String key, Class<T> type);
    void refresh(String key);
}
```

### `CacheService`

```java
public interface CacheService {
    <T> Optional<T> get(String key, Class<T> type);
    void put(String key, Object value, Duration ttl);
    void evict(String key);
}
```

## 7. 请求对象

### `ChatCommand`

```java
public record ChatCommand(
    Long tenantId,
    Long appId,
    String userId,
    String scene,
    String modelCode,
    List<Message> messages,
    Map<String, Object> variables,
    boolean stream,
    String traceId
) {}
```

### `ChatResult`

```java
public record ChatResult(
    String requestId,
    String traceId,
    String modelCode,
    String content,
    int promptTokens,
    int completionTokens,
    int totalTokens,
    BigDecimal cost
) {}
```

### `ChatChunk`

```java
public record ChatChunk(
    String requestId,
    String traceId,
    String delta,
    boolean done
) {}
```

### `EmbeddingCommand`

```java
public record EmbeddingCommand(
    Long tenantId,
    Long appId,
    String userId,
    String modelCode,
    List<String> texts,
    String traceId
) {}
```

## 8. 核心上下文对象

### `RequestContext`

```java
public record RequestContext(
    String requestId,
    String traceId,
    Long tenantId,
    Long appId,
    String userId,
    String scene,
    String clientIp,
    Map<String, String> headers
) {}
```

### `RouteContext`

```java
public record RouteContext(
    RequestContext requestContext,
    String preferredModelCode,
    Integer maxLatencyMs,
    BigDecimal maxCost
) {}
```

### `SafetyContext`

```java
public record SafetyContext(
    Long tenantId,
    Long appId,
    String scene,
    String userId
) {}
```

### `QuotaContext`

```java
public record QuotaContext(
    Long tenantId,
    Long appId,
    String quotaType,
    long requestedAmount
) {}
```

## 9. 推荐调用链

```text
Controller
→ AppService
→ QuotaDomainService
→ SafetyAppService
→ RoutingAppService
→ PromptAppService
→ LangChain4jAdapter / ModelClient
→ AuditAppService
→ BillingAppService
→ Response
```

