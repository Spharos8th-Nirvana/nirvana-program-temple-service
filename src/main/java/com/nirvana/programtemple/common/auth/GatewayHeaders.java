package com.nirvana.programtemple.common.auth;

// Gateway 가 JWT 를 검증한 뒤 넘기는 내부 헤더 이름 (auth 공유 규칙 4번, 컨벤션 10)
public final class GatewayHeaders {

	public static final String USER_ID = "X-User-Id";

	private GatewayHeaders() {
	}
}
