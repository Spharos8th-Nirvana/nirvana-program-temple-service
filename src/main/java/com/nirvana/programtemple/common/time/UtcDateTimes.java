package com.nirvana.programtemple.common.time;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

// DATETIME 칸은 UTC 로 저장하고, API 는 ISO 8601 + Z 로 내보낸다 (컨벤션 04, 08)
// 접속 시간대 설정(DB 접속 URL 의 serverTimezone)과 상관없이 UTC 값을 직접 만든다
public final class UtcDateTimes {

	private UtcDateTimes() {
	}

	public static LocalDateTime now() {
		return LocalDateTime.now(ZoneOffset.UTC);
	}

	public static Instant toInstant(LocalDateTime utcDateTime) {
		return utcDateTime == null ? null : utcDateTime.toInstant(ZoneOffset.UTC);
	}
}
