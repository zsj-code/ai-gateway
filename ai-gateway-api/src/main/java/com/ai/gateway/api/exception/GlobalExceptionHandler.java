package com.ai.gateway.api.exception;

import com.ai.gateway.common.ApiResponse;
import com.ai.gateway.common.ErrorCode;
import com.ai.gateway.common.GatewayException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(GatewayException.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleGatewayException(GatewayException ex) {
        HttpStatus status = mapStatus(ex.getErrorCode());
        return Mono.just(ResponseEntity.status(status)
                .body(new ApiResponse<>(ex.getErrorCode().code(), ex.getMessage(), null)));
    }

    @ExceptionHandler(Exception.class)
    public Mono<ResponseEntity<ApiResponse<Void>>> handleException(Exception ex) {
        return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail(ErrorCode.INTERNAL_ERROR)));
    }

    private HttpStatus mapStatus(ErrorCode errorCode) {
        return switch (errorCode) {
            case BAD_REQUEST -> HttpStatus.BAD_REQUEST;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case TOO_MANY_REQUESTS -> HttpStatus.TOO_MANY_REQUESTS;
            case MODEL_ERROR -> HttpStatus.BAD_GATEWAY;
            case INTERNAL_ERROR, SUCCESS -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
