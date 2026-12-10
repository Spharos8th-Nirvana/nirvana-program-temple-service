package com.nirvana.programtemple.program.entity;

import java.time.Duration;
import java.time.LocalDateTime;

// [12/6 수연 '일주일'정책 추가] 프로그램·회차를 행째 지울 수 있는 기간 (결정 0015)
// 오픈 전이면 언제든, 오픈 후에는 1주일 이하(7일 포함)일 때만 하드 삭제할 수 있다
// 결정 문서의 프로그램 문구는 "1주일 미만"이지만 회차 문구(7일 포함)에 맞춰 하나로 둔다 [임의]
public final class HardDeleteWindow {

	public static final Duration PERIOD = Duration.ofDays(7);

	private HardDeleteWindow() {
	}

	public static boolean isOpen(LocalDateTime openedAt, LocalDateTime now) {
		return openedAt == null || !now.isAfter(openedAt.plus(PERIOD));
	}
}
