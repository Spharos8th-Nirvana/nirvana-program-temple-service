package com.nirvana.programtemple.common.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

// 무한 스크롤 목록 조건 (#144). ?cursor=...&size=20
// 첫 요청은 cursor 없이, 다음 요청은 응답의 nextCursor 를 그대로 보낸다
public record CursorQuery(
	@Size(max = CURSOR_MAX) String cursor,
	@Min(1) @Max(MAX_SIZE) Integer size
) {

	public static final int DEFAULT_SIZE = 20;
	public static final int MAX_SIZE = 100;
	// 검색 결과는 처음부터 1만 건까지만 준다 (12/12 프론트 합의)
	public static final int MAX_RESULTS = 10_000;
	static final int CURSOR_MAX = 500;

	public CursorQuery {
		cursor = cursor == null || cursor.isBlank() ? null : cursor;
		size = size == null ? DEFAULT_SIZE : size;
	}
}
