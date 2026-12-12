package com.nirvana.programtemple.program.dto.request;

import java.util.List;

import com.nirvana.programtemple.common.request.CursorCodec;

// 사용자 프로그램 목록 커서 (#144). 최신 등록 순(id 내림차순)이라 마지막으로 준 프로그램 id 다음부터 읽는다
public record ProgramCursor(long lastId, int served) {

	private static final String KIND = "PROGRAM";

	// 첫 요청이면 null
	public static ProgramCursor decode(String cursor) {
		if (cursor == null) {
			return null;
		}
		List<String> fields = CursorCodec.decode(cursor, 3);
		if (!KIND.equals(fields.get(0))) {
			throw CursorCodec.invalid();
		}
		return new ProgramCursor(CursorCodec.toLong(fields.get(1)), CursorCodec.toServed(fields.get(2)));
	}

	public String encode() {
		return CursorCodec.encode(KIND, String.valueOf(lastId), String.valueOf(served));
	}
}
