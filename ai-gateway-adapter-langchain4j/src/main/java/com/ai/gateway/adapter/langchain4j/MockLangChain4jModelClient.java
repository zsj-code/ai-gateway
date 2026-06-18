package com.ai.gateway.adapter.langchain4j;

import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.ModelClient;
import com.ai.gateway.common.RenderedPrompt;
import com.ai.gateway.common.RoutedModel;
import com.ai.gateway.domain.service.CostDomainService;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
public class MockLangChain4jModelClient implements ModelClient {
    private final CostDomainService costDomainService;

    public MockLangChain4jModelClient(CostDomainService costDomainService) {
        this.costDomainService = costDomainService;
    }

    @Override
    public Mono<ChatResult> chat(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        String content = buildResponse(command, renderedPrompt, routedModel);
        int promptTokens = estimateTokens(renderedPrompt.content());
        int completionTokens = estimateTokens(content);
        BigDecimal cost = costDomainService.calculateCost(promptTokens, completionTokens);
        return Mono.just(new ChatResult(
                requestId(),
                command.traceId(),
                routedModel.modelCode(),
                content,
                promptTokens,
                completionTokens,
                promptTokens + completionTokens,
                cost
        ));
    }

    @Override
    public Flux<ChatChunk> stream(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        String content = buildResponse(command, renderedPrompt, routedModel);
        String[] parts = content.split(" ");
        return Flux.fromArray(parts)
                .index()
                .delayElements(Duration.ofMillis(40))
                .map(tuple -> new ChatChunk(requestId(), command.traceId(), tuple.getT2() + " ", false))
                .concatWithValues(new ChatChunk(requestId(), command.traceId(), "", true));
    }

    @Override
    public Mono<EmbeddingResult> embed(EmbeddingCommand command, RoutedModel routedModel) {
        List<List<Double>> vectors = command.texts().stream()
                .map(text -> List.of(
                        (double) text.length(),
                        text.chars().filter(Character::isLetter).count() * 1.0,
                        text.chars().filter(Character::isDigit).count() * 1.0
                ))
                .toList();
        return Mono.just(new EmbeddingResult(requestId(), command.traceId(), routedModel.modelCode(), vectors));
    }

    private String buildResponse(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel) {
        String lastUserMessage = command.messages() == null || command.messages().isEmpty()
                ? ""
                : command.messages().get(command.messages().size() - 1).content();
        return "Mock response from " + routedModel.modelName() + ": " + renderedPrompt.content() + " | " + lastUserMessage;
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

