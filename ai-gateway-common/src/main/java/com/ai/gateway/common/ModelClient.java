package com.ai.gateway.common;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ModelClient {
    Mono<ChatResult> chat(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel);

    Flux<ChatChunk> stream(ChatCommand command, RenderedPrompt renderedPrompt, RoutedModel routedModel);

    Mono<EmbeddingResult> embed(EmbeddingCommand command, RoutedModel routedModel);
}

