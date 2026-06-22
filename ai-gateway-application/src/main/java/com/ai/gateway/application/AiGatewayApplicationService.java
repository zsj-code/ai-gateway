package com.ai.gateway.application;

import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatChunk;
import com.ai.gateway.common.ChatResult;
import com.ai.gateway.common.EmbeddingCommand;
import com.ai.gateway.common.EmbeddingResult;
import com.ai.gateway.common.StopChatCommand;
import com.ai.gateway.common.StopChatResult;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface AiGatewayApplicationService {
    Mono<ChatResult> chat(ChatCommand command);

    Flux<ChatChunk> streamChat(ChatCommand command);

    Mono<StopChatResult> stopChat(StopChatCommand command);

    Mono<EmbeddingResult> embed(EmbeddingCommand command);
}

