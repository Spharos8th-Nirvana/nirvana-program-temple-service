package com.nirvana.programtemple.temple.dto.request;

import java.util.List;

import com.nirvana.programtemple.common.request.CursorCodec;

// 사용자 사찰 목록 커서 (#144). 사찰명 정렬 + 같은 이름이면 id 오름차순이라 마지막 사찰의 이름·id 다음부터 읽는다
// 정렬이 바뀐 요청에 예전 커서를 보내면 위치가 맞지 않으므로 400
public record TempleCursor(TempleSort sort, String lastName, long lastId, int served) {

	// 첫 요청이면 null
	public static TempleCursor decode(String cursor, TempleSort sort) {
		if (cursor == null) {
			return null;
		}
		List<String> fields = CursorCodec.decode(cursor, 4);
		if (!sort.name().equals(fields.get(0))) {
			throw CursorCodec.invalid();
		}
		return new TempleCursor(sort, fields.get(1), CursorCodec.toLong(fields.get(2)),
			CursorCodec.toServed(fields.get(3)));
	}

	public String encode() {
		return CursorCodec.encode(sort.name(), lastName, String.valueOf(lastId), String.valueOf(served));
	}
}
