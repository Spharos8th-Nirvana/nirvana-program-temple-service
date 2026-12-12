package com.nirvana.programtemple.common.response;

import java.util.List;

// 무한 스크롤 목록 응답 (#144). hasNext 가 false 면 nextCursor 는 null
public record CursorResponse<T>(List<T> content, String nextCursor, boolean hasNext) {

	public static <T> CursorResponse<T> next(List<T> content, String nextCursor) {
		return new CursorResponse<>(content, nextCursor, true);
	}

	public static <T> CursorResponse<T> last(List<T> content) {
		return new CursorResponse<>(content, null, false);
	}
}
