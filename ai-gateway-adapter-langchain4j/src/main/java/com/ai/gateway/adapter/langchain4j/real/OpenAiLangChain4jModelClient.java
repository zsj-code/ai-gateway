package com.ai.gateway.adapter.langchain4j.real;

import com.ai.gateway.adapter.langchain4j.config.LangChain4jProperties;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.ModelClient;
import com.ai.gateway.common.RenderedPrompt;
import com.ai.gateway.common.RoutedModel;
import com.ai.gateway.common.StreamCancellationRegistry;
import com.ai.gateway.domain.model.ModelProvider;
import com.ai.gateway.domain.port.ModelProviderRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.StreamingResponseHandler;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiEmbeddingModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import org.springframework.util.StringUtils;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public class OpenAiLangChain4jModelClient implements ModelClient {
    private final LangChain4jProperties properties;
    private final ModelProviderRepository modelProviderRepository;
    private final ObjectMapper objectMapper;
    private final StreamCancellationRegistry streamCancellationRegistry;

    public OpenAiLangChain4jModelClient(LangChain4jProperties properties,
                                        ModelProviderRepository modelProviderRepository,
                                        ObjectMapper objectMapper,
                                        StreamCancellationRegistry streamCancellationRegistry) {
        this.properties = properties;
        this.modelProviderRepository = modelProviderRepository;
        this.objectMapper = objectMapper;
        this.streamCancellationRegistry = streamCancellationRegistry;
    }

    @Override
    public Mono<ChatResult> chat(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        return Mono.fromSupplier(() -> {
            OpenAiChatModel chatModel = buildChatModel(routedModel);
            Response<AiMessage> response = chatModel.generate(toPromptMessages(renderedPrompt));
            String content = response.content() == null ? "" : response.content().text();
            TokenUsage tokenUsage = response.tokenUsage();
            int promptTokens = tokenCount(tokenUsage == null ? null : tokenUsage.inputTokenCount(), renderedPrompt.content());
            int completionTokens = tokenCount(tokenUsage == null ? null : tokenUsage.outputTokenCount(), content);
            int totalTokens = tokenCount(tokenUsage == null ? null : tokenUsage.totalTokenCount(), promptTokens + completionTokens);
            BigDecimal cost = calculateCost(promptTokens, completionTokens);
            return new ChatResult(
                    requestId(),
                    command.traceId(),
                    routedModel.modelCode(),
                    content,
                    promptTokens,
                    completionTokens,
                    totalTokens,
                    cost
            );
        });
    }

    @Override
    public Flux<ChatChunk> stream(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        return Flux.create(sink -> {
            String requestId = requestId();
            AtomicBoolean cancelled = new AtomicBoolean(false);
            AtomicBoolean terminated = new AtomicBoolean(false);

            Runnable cancelAction = () -> {
                if (cancelled.compareAndSet(false, true)) {
                    streamCancellationRegistry.clear(command.traceId());
                }
            };
            Disposable cancelDisposable = cancelAction::run;

            streamCancellationRegistry.register(command.traceId(), cancelAction);
            sink.onCancel(cancelDisposable);
            sink.onDispose(cancelDisposable);

            OpenAiStreamingChatModel chatModel = buildStreamingChatModel(routedModel);
            chatModel.generate(toPromptMessages(renderedPrompt), new StreamingResponseHandler<>() {
                @Override
                public void onNext(String token) {
                    if (cancelled.get() || terminated.get() || !StringUtils.hasText(token)) {
                        return;
                    }
                    sink.next(new ChatChunk(requestId, command.traceId(), token, false));
                }

                @Override
                public void onComplete(Response<AiMessage> response) {
                    if (terminated.compareAndSet(false, true) && !cancelled.get()) {
                        sink.next(new ChatChunk(requestId, command.traceId(), "", true));
                        sink.complete();
                    }
                    streamCancellationRegistry.clear(command.traceId());
                }

                @Override
                public void onError(Throwable error) {
                    if (terminated.compareAndSet(false, true) && !cancelled.get()) {
                        sink.error(error);
                    }
                    streamCancellationRegistry.clear(command.traceId());
                }
            });
        });
    }

    @Override
    public Mono<EmbeddingResult> embed(EmbeddingCommand command, RoutedModel routedModel) {
        return Mono.fromSupplier(() -> {
            OpenAiEmbeddingModel embeddingModel = buildEmbeddingModel(routedModel);
            List<TextSegment> segments = command.texts().stream()
                    .map(TextSegment::from)
                    .toList();
            Response<List<Embedding>> response = embeddingModel.embedAll(segments);
            List<List<Double>> vectors = response.content().stream()
                    .map(this::toVector)
                    .toList();
            return new EmbeddingResult(
                    requestId(),
                    command.traceId(),
                    routedModel.modelCode(),
                    vectors
            );
        });
    }

    private OpenAiChatModel buildChatModel(RoutedModel routedModel) {
        ProviderSettings settings = resolveProviderSettings(routedModel);
        return OpenAiChatModel.builder()
                .apiKey(settings.apiKey())
                .baseUrl(settings.baseUrl())
                .modelName(routedModel.modelCode())
                .temperature(properties.getTemperature())
                .maxTokens(properties.getMaxTokens())
                .timeout(timeout())
                .build();
    }

    private OpenAiStreamingChatModel buildStreamingChatModel(RoutedModel routedModel) {
        ProviderSettings settings = resolveProviderSettings(routedModel);
        return OpenAiStreamingChatModel.builder()
                .apiKey(settings.apiKey())
                .baseUrl(settings.baseUrl())
                .modelName(routedModel.modelCode())
                .temperature(properties.getTemperature())
                .maxTokens(properties.getMaxTokens())
                .timeout(timeout())
                .build();
    }

    private OpenAiEmbeddingModel buildEmbeddingModel(RoutedModel routedModel) {
        ProviderSettings settings = resolveProviderSettings(routedModel);
        String modelName = StringUtils.hasText(properties.getEmbeddingModelName())
                ? properties.getEmbeddingModelName()
                : routedModel.modelCode();
        return OpenAiEmbeddingModel.builder()
                .apiKey(settings.apiKey())
                .baseUrl(settings.baseUrl())
                .modelName(modelName)
                .timeout(timeout())
                .build();
    }

    private ProviderSettings resolveProviderSettings(RoutedModel routedModel) {
        ModelProvider provider = modelProviderRepository.findByCode(routedModel.providerCode())
                .orElseThrow(() -> new IllegalStateException("model provider not found: " + routedModel.providerCode()));

        String apiKey = extractApiKey(provider.authConfig());
        if (!StringUtils.hasText(apiKey)) {
            apiKey = properties.getApiKey();
        }
        if (!StringUtils.hasText(apiKey)) {
            throw new IllegalStateException("apiKey is required");
        }

        String baseUrl = StringUtils.hasText(provider.baseUrl()) ? provider.baseUrl() : properties.getBaseUrl();
        if (!StringUtils.hasText(baseUrl)) {
            throw new IllegalStateException("baseUrl is required");
        }

        return new ProviderSettings(apiKey, baseUrl);
    }

    private List<ChatMessage> toPromptMessages(RenderedPrompt renderedPrompt) {
        List<ChatMessage> output = new ArrayList<>();
        // Map split request fields back to role-aware model messages instead of flattening everything into one user text.
        if (StringUtils.hasText(renderedPrompt.systemPrompt())) {
            output.add(SystemMessage.from(renderedPrompt.systemPrompt().trim()));
        }
        if (renderedPrompt.messages() != null) {
            for (com.ai.gateway.common.ChatMessage message : renderedPrompt.messages()) {
                if (message == null || !StringUtils.hasText(message.content())) {
                    continue;
                }
                output.add(toPromptMessage(message));
            }
        }
        if (StringUtils.hasText(renderedPrompt.userPrompt())) {
            output.add(UserMessage.from(renderedPrompt.userPrompt().trim()));
        }
        if (output.isEmpty()) {
            output.add(UserMessage.from(renderedPrompt.content() == null ? "" : renderedPrompt.content()));
        }
        return output;
    }

    private ChatMessage toPromptMessage(com.ai.gateway.common.ChatMessage message) {
        String role = message.role() == null ? "" : message.role().trim().toLowerCase();
        String content = message.content() == null ? "" : message.content().trim();
        return switch (role) {
            case "system" -> SystemMessage.from(content);
            case "assistant", "ai" -> AiMessage.from(content);
            case "user", "" -> UserMessage.from(content);
            default -> UserMessage.from("[" + message.role() + "] " + content);
        };
    }

    private List<Double> toVector(Embedding embedding) {
        List<Double> output = new ArrayList<>(embedding.vectorAsList().size());
        for (Float item : embedding.vectorAsList()) {
            output.add(item == null ? 0D : item.doubleValue());
        }
        return output;
    }

    private String extractApiKey(String authConfig) {
        if (!StringUtils.hasText(authConfig)) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(authConfig);
            JsonNode apiKey = node.get("apiKey");
            return apiKey == null ? null : apiKey.asText(null);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse provider authConfig", ex);
        }
    }

    private Duration timeout() {
        return Duration.ofSeconds(Math.max(1, properties.getRequestTimeoutSeconds()));
    }

    private int tokenCount(Integer actual, String fallbackText) {
        if (actual != null && actual >= 0) {
            return actual;
        }
        return estimateTokens(fallbackText);
    }

    private int tokenCount(Integer actual, int fallbackCount) {
        if (actual != null && actual >= 0) {
            return actual;
        }
        return Math.max(0, fallbackCount);
    }

    private BigDecimal calculateCost(int promptTokens, int completionTokens) {
        BigDecimal input = BigDecimal.valueOf(promptTokens).multiply(new BigDecimal("0.00001"));
        BigDecimal output = BigDecimal.valueOf(completionTokens).multiply(new BigDecimal("0.00002"));
        return input.add(output).setScale(6, java.math.RoundingMode.HALF_UP);
    }

    private int estimateTokens(String text) {
        if (text == null || text.isBlank()) {
            return 0;
        }
        return Math.max(1, text.length() / 4);
    }

    private String requestId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    private record ProviderSettings(String apiKey, String baseUrl) {
    }
}
