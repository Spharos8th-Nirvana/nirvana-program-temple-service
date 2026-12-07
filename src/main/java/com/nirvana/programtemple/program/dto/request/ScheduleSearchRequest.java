package com.nirvana.programtemple.program.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.AssertTrue;

// 회차 목록 날짜 조건 (와이어프레임 운영자 Op4 일정·정원 월 캘린더)
// ?from=2026-11-01&to=2026-11-30 → 입실일(operationStartDate)이 그 사이(양끝 포함)인 회차
// 둘 다 비우면 날짜 조건 없음
public record ScheduleSearchRequest(
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
	@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
) {

	@AssertTrue(message = "조회 시작일은 종료일보다 늦을 수 없습니다.")
	public boolean isRangeValid() {
		return from == null || to == null || !from.isAfter(to);
	}
}
