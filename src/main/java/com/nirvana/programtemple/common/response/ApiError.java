package com.nirvana.programtemple.common.response;

public record ApiError(String code, String message, String traceId) {
}
