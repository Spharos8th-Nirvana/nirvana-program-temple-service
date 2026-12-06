package com.nirvana.programtemple.common.response;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, List<FieldErrorDetail> details, String traceId) {

	public ApiError(String code, String message, String traceId) {
		this(code, message, null, traceId);
	}

	public record FieldErrorDetail(String field, String reason) {
	}
}
