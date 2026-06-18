package com.ai.gateway.application.support;

import com.ai.gateway.common.ChatCommand;
import com.ai.gateway.common.ChatResult;
import reactor.core.publisher.Mono;

public interface AuditPublisher {
    Mono<Void> publishSuccess(ChatCommand command, ChatResult result);

    Mono<Void> publishFailure(ChatCommand command, Throwable error);

    Mono<Void> publishStreamComplete(ChatCommand command);
}
