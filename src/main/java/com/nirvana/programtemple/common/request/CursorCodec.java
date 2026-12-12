package com.nirvana.programtemple.common.request;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;

// 커서 값을 주소에 넣을 수 있는 문자열로 바꾼다. 칸마다 Base64URL 로 바꿔 '.' 로 잇는다
// 프론트는 내용을 해석하지 않고 받은 그대로 돌려준다. 읽을 수 없으면 400 INVALID_REQUEST
public final class CursorCodec {

	private static final String SEPARATOR = ".";
	private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
	private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

	private CursorCodec() {
	}

	public static String encode(String... values) {
		return String.join(SEPARATOR, Arrays.stream(values)
			.map(value -> ENCODER.encodeToString(value.getBytes(StandardCharsets.UTF_8)))
			.toList());
	}

	// 칸 수가 다르거나 Base64 가 아니면 잘못된 커서
	public static List<String> decode(String cursor, int fieldCount) {
		String[] parts = cursor.split("\\" + SEPARATOR, -1);
		if (parts.length != fieldCount) {
			throw invalid();
		}
		try {
			return Arrays.stream(parts)
				.map(part -> new String(DECODER.decode(part), StandardCharsets.UTF_8))
				.toList();
		} catch (IllegalArgumentException e) {
			throw invalid();
		}
	}

	public static long toLong(String value) {
		try {
			return Long.parseLong(value);
		} catch (NumberFormatException e) {
			throw invalid();
		}
	}

	// 지금까지 준 건수. 0 이상 1만 이하만 허용
	public static int toServed(String value) {
		long served = toLong(value);
		if (served < 0 || served > CursorQuery.MAX_RESULTS) {
			throw invalid();
		}
		return (int)served;
	}

	public static BusinessException invalid() {
		return new BusinessException(CommonErrorCode.INVALID_REQUEST);
	}
}
