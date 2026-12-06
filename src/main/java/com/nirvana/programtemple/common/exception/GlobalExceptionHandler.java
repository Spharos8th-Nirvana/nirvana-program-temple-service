package com.nirvana.programtemple.common.exception;

import java.util.List;

import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.nirvana.programtemple.common.auth.InternalAuthException;
import com.nirvana.programtemple.common.response.ApiError;
import com.nirvana.programtemple.common.response.ApiError.FieldErrorDetail;
import com.nirvana.programtemple.common.response.ApiResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final String TRACE_ID_KEY = "traceId";
	private static final String TYPE_MISMATCH_REASON = "형식이 올바르지 않습니다.";

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<Void>> handleBusiness(BusinessException e) {
		return respond(e.getErrorCode(), null);
	}

	// 내부 인증 필터·계정 유형 검사에서 막힌 요청. 이 핸들러가 없으면 아래 Exception 핸들러로 가서 500 이 된다
	@ExceptionHandler(InternalAuthException.class)
	public ResponseEntity<ApiResponse<Void>> handleInternalAuth(InternalAuthException e) {
		CommonErrorCode errorCode = switch (e.reason()) {
			case INVALID_INTERNAL_TOKEN -> CommonErrorCode.INVALID_INTERNAL_TOKEN;
			case UNAUTHORIZED -> CommonErrorCode.UNAUTHORIZED;
			case FORBIDDEN -> CommonErrorCode.FORBIDDEN;
		};
		return respond(errorCode, null);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidArgument(MethodArgumentNotValidException e) {
		List<FieldErrorDetail> details = e.getBindingResult().getFieldErrors().stream()
			.map(this::toDetail)
			.toList();
		return respond(CommonErrorCode.VALIDATION_FAILED, details);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ApiResponse<Void>> handleInvalidParameter(HandlerMethodValidationException e) {
		List<FieldErrorDetail> details = e.getParameterValidationResults().stream()
			.flatMap(result -> result.getResolvableErrors().stream()
				.map(error -> new FieldErrorDetail(
					result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
			.toList();
		return respond(CommonErrorCode.VALIDATION_FAILED, details);
	}

	@ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
	public ResponseEntity<ApiResponse<Void>> handleUnreadableRequest(Exception e) {
		return respond(CommonErrorCode.INVALID_REQUEST, null);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiResponse<Void>> handleNoResource(NoResourceFoundException e) {
		return respond(CommonErrorCode.NOT_FOUND, null);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiResponse<Void>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException e) {
		return respond(CommonErrorCode.METHOD_NOT_ALLOWED, null);
	}

	// 동시 수정(낙관적 잠금)이나, 사전 확인을 빠져나간 유니크 키 충돌
	@ExceptionHandler({ObjectOptimisticLockingFailureException.class, DataIntegrityViolationException.class})
	public ResponseEntity<ApiResponse<Void>> handleConflict(Exception e) {
		log.warn("Data conflict: {}", e.getClass().getSimpleName());
		return respond(CommonErrorCode.CONFLICT, null);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleUnexpected(Exception e) {
		log.error("Unexpected error", e);
		return respond(CommonErrorCode.INTERNAL_SERVER_ERROR, null);
	}

	private FieldErrorDetail toDetail(FieldError error) {
		String reason = error.isBindingFailure() ? TYPE_MISMATCH_REASON : error.getDefaultMessage();
		return new FieldErrorDetail(error.getField(), reason);
	}

	private ResponseEntity<ApiResponse<Void>> respond(ErrorCode errorCode, List<FieldErrorDetail> details) {
		// [논의 필요] Trace ID 설정(Micrometer Tracing) 도입 시점·담당 (팀). 지금은 traceId 가 비어 나간다
		// Trace ID 를 못 구해도 오류 응답은 나가야 한다 (컨벤션 05 5.3)
		String traceId = MDC.get(TRACE_ID_KEY);
		ApiError error = new ApiError(errorCode.getCode(), errorCode.getMessage(), details, traceId);
		return ResponseEntity.status(errorCode.getStatus()).body(ApiResponse.failure(error));
	}
}
