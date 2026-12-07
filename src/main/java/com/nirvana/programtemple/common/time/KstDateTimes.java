package com.nirvana.programtemple.common.time;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

// DATE·TIME 칸(회차 날짜·시각)은 한국 현지 값이라, 비교할 "지금"도 한국 시각으로 만든다 (컨벤션 04)
public final class KstDateTimes {

	private static final ZoneId KST = ZoneId.of("Asia/Seoul");

	private KstDateTimes() {
	}

	public static LocalDateTime now() {
		return LocalDateTime.now(KST);
	}

	public static LocalDate today() {
		return LocalDate.now(KST);
	}

	// 한국 날짜의 0시를 UTC 일시로. createdAt 같은 UTC 칸을 한국 날짜로 거를 때 쓴다
	public static LocalDateTime startOfDayInUtc(LocalDate kstDate) {
		return kstDate.atStartOfDay(KST).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime();
	}
}
