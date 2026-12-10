package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

class ProgramTimetableTest {

	private static final String OPERATOR_UUID = UUID.randomUUID().toString();
	private static final LocalTime FIVE_AM = LocalTime.of(5, 0);
	private static final LocalTime SIX_AM = LocalTime.of(6, 0);

	@Test
	void dayProgram_allowsOnlyFirstDay() {
		Program dayProgram = program(0);

		assertThat(timetable(dayProgram, 1, FIVE_AM, SIX_AM).getDayNo()).isEqualTo(1);
		assertInvalid(() -> timetable(dayProgram, 2, FIVE_AM, SIX_AM));
	}

	@Test
	void oneNightProgram_allowsUpToSecondDay() {
		Program oneNight = program(1);

		assertThat(timetable(oneNight, 2, FIVE_AM, SIX_AM).getDayNo()).isEqualTo(2);
		assertInvalid(() -> timetable(oneNight, 3, FIVE_AM, SIX_AM));
	}

	@Test
	void rejectsDayZero() {
		assertInvalid(() -> timetable(program(1), 0, FIVE_AM, SIX_AM));
	}

	@Test
	void rejectsStartNotBeforeEnd() {
		assertInvalid(() -> timetable(program(0), 1, SIX_AM, SIX_AM));
		assertInvalid(() -> timetable(program(0), 1, SIX_AM, FIVE_AM));
	}

	private static ProgramTimetable timetable(Program program, int dayNo, LocalTime start, LocalTime end) {
		return ProgramTimetable.builder()
			.program(program)
			.dayNo(dayNo)
			.startTime(start)
			.endTime(end)
			.title("새벽 예불")
			.createdBy(OPERATOR_UUID)
			.build();
	}

	private static Program program(int nights) {
		return Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("템플스테이")
			.category(nights == 0 ? ProgramCategory.DAY : ProgramCategory.OVERNIGHT)
			.adultPrice(30000)
			.youthPrice(20000)
			.nights(nights)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID)
			.build();
	}

	private static void assertInvalid(Runnable action) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.INVALID_TIMETABLE);
	}
}
