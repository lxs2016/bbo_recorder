package com.ambition.bbo.common;

public record ApiErrorResponse(
        String code,
        String message,
        String traceId
) {
}
