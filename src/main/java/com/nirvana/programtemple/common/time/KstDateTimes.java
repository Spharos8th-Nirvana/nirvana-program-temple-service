package com.nirvana.programtemple.common.time;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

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
}
