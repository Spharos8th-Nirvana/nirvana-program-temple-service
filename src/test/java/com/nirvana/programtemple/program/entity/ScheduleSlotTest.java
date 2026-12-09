package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ScheduleSlotTest {

	// 2027-01-10 14:00 입실, 2027-01-11 11:00 퇴실
	private final ScheduleSlot slot = ScheduleSlot.of(LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 11),
		LocalTime.of(14, 0), LocalTime.of(11, 0));

	@ParameterizedTest
	@CsvSource({
		"2027-01-10T13:59:59, UPCOMING",
		"2027-01-10T14:00:00, IN_PROGRESS",
		"2027-01-11T10:59:59, IN_PROGRESS",
		"2027-01-11T11:00:00, ENDED"
	})
	void progressAt_followsCheckInAndCheckOut(LocalDateTime at, ScheduleProgress expected) {
		assertThat(slot.progressAt(at)).isEqualTo(expected);
	}
}
