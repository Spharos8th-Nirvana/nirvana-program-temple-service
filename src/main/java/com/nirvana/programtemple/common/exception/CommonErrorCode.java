package com.nirvana.programtemple.common.exception;

import org.springframework.http.HttpStatus;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

// 팀 공통 에러 코드 이름 (auth 담당 공유 규칙 3번)
@Getter
@RequiredArgsConstructor
public enum CommonErrorCode implements ErrorCode {

	VALIDATION_FAILED(HttpStatus.BAD_REQUEST, "입력값을 확인해주세요."),
	INVALID_REQUEST(HttpStatus.BAD_REQUEST, "잘못된 요청입니다."),
	UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "인증 정보가 없습니다."),
	// Gateway 를 거치지 않은 요청: 내부 토큰이 없거나 다르고, 신원 헤더가 빠졌거나 형식이 틀림
	INVALID_INTERNAL_TOKEN(HttpStatus.UNAUTHORIZED, "내부 인증 정보가 올바르지 않습니다."),
	FORBIDDEN(HttpStatus.FORBIDDEN, "접근 권한이 없습니다."),
	NOT_FOUND(HttpStatus.NOT_FOUND, "요청한 주소를 찾을 수 없습니다."),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "지원하지 않는 요청 방식입니다."),
	// [논의 필요] CONFLICT(409) 공통 코드 추가 여부 (채연님). 동시 수정·유니크 키 충돌용으로 추가했다
	CONFLICT(HttpStatus.CONFLICT, "다른 요청과 충돌했습니다. 다시 시도해주세요."),
	INTERNAL_SERVER_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "일시적인 오류가 발생했습니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
