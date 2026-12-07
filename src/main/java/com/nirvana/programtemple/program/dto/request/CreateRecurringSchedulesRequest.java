package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.SCHEDULE_CAPACITY_MIN;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.annotation.JsonFormat;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

// 회차 반복 등록 (와이어프레임 운영자 Op4 "반복 등록: 매주 금요일 · 2026-12-31까지")
// 첫 회차(operationStartDate~operationEndDate, startTime~endTime)를 기준으로
// repeatUntil 까지 daysOfWeek 에 해당하는 입실일마다 같은 박수·시각·정원의 회차를 만든다
// 예: 11-20(금)~11-21 15:00~11:00, daysOfWeek=[FRIDAY], repeatUntil=12-31 → 11-20, 11-27, ... 12-25 입실 회차
public record CreateRecurringSchedulesRequest(
	@NotNull LocalDate operationStartDate,
	@NotNull LocalDate operationEndDate,
	@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
	@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
	@NotNull @Min(SCHEDULE_CAPACITY_MIN) Integer maxCapacity,
	@NotEmpty Set<DayOfWeek> daysOfWeek,
	@NotNull LocalDate repeatUntil
) {

	// [임의] 한 번에 만들 수 있는 회차 수 상한. 매일 반복으로 약 3개월
	public static final int MAX_OCCURRENCES = 100;

	@AssertTrue(message = "반복 종료일은 첫 회차 입실일보다 빠를 수 없습니다.")
	public boolean isRepeatRangeValid() {
		return operationStartDate == null || repeatUntil == null || !repeatUntil.isBefore(operationStartDate);
	}

	// 만들 회차의 입실일 목록 (첫 입실일 포함, 요일이 맞는 날만)
	public List<LocalDate> startDates() {
		List<LocalDate> dates = new ArrayList<>();
		for (LocalDate date = operationStartDate; !date.isAfter(repeatUntil); date = date.plusDays(1)) {
			if (daysOfWeek.contains(date.getDayOfWeek())) {
				dates.add(date);
			}
		}
		return dates;
	}

	// 첫 회차의 박수(퇴실일 − 입실일). 반복 회차도 같은 박수로 만든다
	public long nights() {
		return ChronoUnit.DAYS.between(operationStartDate, operationEndDate);
	}
}
