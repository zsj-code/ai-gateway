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
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OpenAiLangChain4jModelClient implements ModelClient {
    private final LangChain4jProperties properties;
    private final Object chatModel;
    private final Object embeddingModel;

    public OpenAiLangChain4jModelClient(LangChain4jProperties properties) {
        this.properties = properties;
        this.chatModel = buildChatModel(properties);
        this.embeddingModel = buildEmbeddingModel(properties);
    }

    @Override
    public Mono<ChatResult> chat(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        return Mono.fromSupplier(() -> {
            String response = invokeGenerate(chatModel, renderedPrompt.content());
            int promptTokens = estimateTokens(renderedPrompt.content());
            int completionTokens = estimateTokens(response);
            BigDecimal cost = calculateCost(promptTokens, completionTokens);
            return new ChatResult(
                    requestId(),
                    command.traceId(),
                    routedModel.modelCode(),
                    response,
                    promptTokens,
                    completionTokens,
                    promptTokens + completionTokens,
                    cost
            );
        });
    }

    @Override
    public Flux<ChatChunk> stream(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        return Mono.fromSupplier(() -> invokeGenerate(chatModel, renderedPrompt.content()))
                .flatMapMany(response -> Flux.fromIterable(splitToChunks(command.traceId(), response)));
    }

    @Override
    public Mono<EmbeddingResult> embed(EmbeddingCommand command, RoutedModel routedModel) {
        return Mono.fromSupplier(() -> {
            List<List<Double>> vectors = new ArrayList<>();
            for (String text : command.texts()) {
                vectors.add(invokeEmbed(embeddingModel, text));
            }
            return new EmbeddingResult(
                    requestId(),
                    command.traceId(),
                    routedModel.modelCode(),
                    vectors
            );
        });
    }

    private Object buildChatModel(LangChain4jProperties properties) {
        String className = "dev.langchain4j.model.openai.OpenAiChatModel";
        return buildProviderModel(className, properties);
    }

    private Object buildEmbeddingModel(LangChain4jProperties properties) {
        String className = "dev.langchain4j.model.openai.OpenAiEmbeddingModel";
        return buildProviderModel(className, properties);
    }

    private Object buildProviderModel(String className, LangChain4jProperties properties) {
        try {
            Class<?> modelClass = Class.forName(className);
            Method builderMethod = modelClass.getMethod("builder");
            Object builder = builderMethod.invoke(null);

            invokeIfPresent(builder, "apiKey", properties.getApiKey());
            invokeIfPresent(builder, "baseUrl", properties.getBaseUrl());
            invokeIfPresent(builder, "modelName", className.contains("Embedding") ? properties.getEmbeddingModelName() : properties.getChatModelName());
            invokeIfPresent(builder, "temperature", properties.getTemperature());
            invokeIfPresent(builder, "maxTokens", properties.getMaxTokens());
            invokeIfPresent(builder, "timeout", Duration.ofSeconds(properties.getRequestTimeoutSeconds()));

            Method buildMethod = builder.getClass().getMethod("build");
            return buildMethod.invoke(builder);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize LangChain4J provider model: " + className, ex);
        }
    }

    private void invokeIfPresent(Object target, String methodName, Object argument) {
        if (argument == null) {
            return;
        }
        try {
            Method method = findCompatibleMethod(target.getClass(), methodName, argument.getClass());
            if (method != null) {
                method.invoke(target, argument);
            }
        } catch (Exception ignored) {
            // Keep initialization resilient: unsupported builder methods are skipped.
        }
    }

    private Method findCompatibleMethod(Class<?> type, String name, Class<?> argumentType) {
        for (Method method : type.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != 1) {
                continue;
            }
            Class<?> parameterType = method.getParameterTypes()[0];
            if (parameterType.isAssignableFrom(argumentType) || wrap(parameterType).isAssignableFrom(wrap(argumentType))) {
                return method;
            }
        }
        return null;
    }

    private Class<?> wrap(Class<?> type) {
        if (!type.isPrimitive()) {
            return type;
        }
        if (type == int.class) return Integer.class;
        if (type == long.class) return Long.class;
        if (type == double.class) return Double.class;
        if (type == float.class) return Float.class;
        if (type == boolean.class) return Boolean.class;
        if (type == short.class) return Short.class;
        if (type == byte.class) return Byte.class;
        if (type == char.class) return Character.class;
        return type;
    }

    private String invokeGenerate(Object model, String prompt) {
        try {
            Method generate = findGenerateMethod(model.getClass());
            Object result = generate.invoke(model, prompt);
            return extractText(result);
        } catch (Exception ex) {
            throw new IllegalStateException("LangChain4J chat invocation failed", ex);
        }
    }

    private Method findGenerateMethod(Class<?> type) throws NoSuchMethodException {
        try {
            return type.getMethod("generate", String.class);
        } catch (NoSuchMethodException ignored) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals("generate") && method.getParameterCount() == 1) {
                    return method;
                }
            }
            throw new NoSuchMethodException("generate");
        }
    }

    private String extractText(Object result) throws Exception {
        if (result == null) {
            return "";
        }
        for (String methodName : List.of("text", "content", "toString")) {
            try {
                Method method = result.getClass().getMethod(methodName);
                Object value = method.invoke(result);
                if (value != null) {
                    return String.valueOf(value);
                }
            } catch (NoSuchMethodException ignored) {
                // try next
            }
        }
        return String.valueOf(result);
    }

    private List<ChatChunk> splitToChunks(String traceId, String response) {
        String[] parts = StringUtils.hasText(response) ? response.split("\\s+") : new String[0];
        List<ChatChunk> chunks = new ArrayList<>();
        String requestId = requestId();
        for (String part : parts) {
            if (!part.isBlank()) {
                chunks.add(new ChatChunk(requestId, traceId, part + " ", false));
            }
        }
        chunks.add(new ChatChunk(requestId, traceId, "", true));
        return chunks;
    }

    @SuppressWarnings("unchecked")
    private List<Double> invokeEmbed(Object model, String text) {
        try {
            Method embedMethod = findEmbedMethod(model.getClass());
            Object result = embedMethod.invoke(model, text);
            return extractVector(result);
        } catch (Exception ex) {
            throw new IllegalStateException("LangChain4J embedding invocation failed", ex);
        }
    }

    private Method findEmbedMethod(Class<?> type) throws NoSuchMethodException {
        try {
            return type.getMethod("embed", String.class);
        } catch (NoSuchMethodException ignored) {
            for (Method method : type.getMethods()) {
                if (method.getName().equals("embed") && method.getParameterCount() == 1) {
                    return method;
                }
            }
            throw new NoSuchMethodException("embed");
        }
    }

    private List<Double> extractVector(Object result) throws Exception {
        if (result == null) {
            return List.of();
        }
        for (String methodName : List.of("vector", "values", "content")) {
            try {
                Method method = result.getClass().getMethod(methodName);
                Object value = method.invoke(result);
                if (value instanceof double[] doubles) {
                    List<Double> output = new ArrayList<>(doubles.length);
                    for (double d : doubles) {
                        output.add(d);
                    }
                    return output;
                }
                if (value instanceof List<?> list) {
                    List<Double> output = new ArrayList<>(list.size());
                    for (Object item : list) {
                        output.add(Double.valueOf(String.valueOf(item)));
                    }
                    return output;
                }
            } catch (NoSuchMethodException ignored) {
                // try next
            }
        }
        return List.of((double) String.valueOf(result).length());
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
}
