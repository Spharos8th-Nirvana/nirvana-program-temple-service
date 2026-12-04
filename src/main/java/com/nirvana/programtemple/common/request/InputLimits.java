package com.nirvana.programtemple.common.request;

// 여러 도메인이 함께 쓰는 입력 길이 제한
public final class InputLimits {

	// [임의] TEXT 칸 최대 글자 수. MySQL TEXT 는 65,535바이트라 한글 4바이트 기준 약 16,000자까지 들어간다
	public static final int TEXT_MAX_LENGTH = 10000;

	// 공백만 있는 값을 막는다. PATCH 처럼 null 은 허용하고 빈 값만 막을 때 @NotBlank 대신 쓴다
	public static final String NOT_BLANK_PATTERN = "(?s).*\\S.*";

	private InputLimits() {
	}
}
