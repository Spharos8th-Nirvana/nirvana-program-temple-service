package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ScheduleSaleTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final String OPERATOR_UUID = UUID.randomUUID().toString();

	@Test
	void bookableOnlyWhenEverythingIsOpen() {
		Program program = activeProgram();

		assertThat(ScheduleSale.of(program, schedule(program), gate(TempleGateStatus.ACTIVE, false)))
			.isEqualTo(new ScheduleSale(true, null));
	}

	@Test
	void closedByScheduleStatus() {
		Program program = activeProgram();
		ProgramSchedule schedule = schedule(program);
		schedule.changeStatus(ProgramScheduleStatus.SUSPENDED, OPERATOR_UUID);

		assertClosed(program, schedule, gate(TempleGateStatus.ACTIVE, false), ScheduleCloseType.SCHEDULE_SUSPENDED);
	}

	@Test
	void closedByProgramStatus() {
		Program program = activeProgram();
		program.changeStatus(ProgramStatus.SUSPENDED, OPERATOR_UUID);

		assertClosed(program, schedule(program), gate(TempleGateStatus.ACTIVE, false),
			ScheduleCloseType.PROGRAM_SUSPENDED);
	}

	@Test
	void closedByTempleStateOrMissingGate() {
		Program program = activeProgram();

		assertClosed(program, schedule(program), gate(TempleGateStatus.INACTIVE, false),
			ScheduleCloseType.TEMPLE_NOT_ACTIVE);
		assertClosed(program, schedule(program), null, ScheduleCloseType.TEMPLE_NOT_ACTIVE);
		assertClosed(program, schedule(program), gate(TempleGateStatus.ACTIVE, true),
			ScheduleCloseType.TEMPLE_STATUS_CHANGING);
	}

	// 사유가 여럿이면 우선순위가 높은 하나만 보낸다
	@Test
	void adminSuspensionWinsOverOtherReasons() {
		Program program = activeProgram();
		program.suspendByAdmin("신고", UUID.randomUUID().toString());
		ProgramSchedule schedule = schedule(program);
		schedule.changeStatus(ProgramScheduleStatus.SUSPENDED, OPERATOR_UUID);

		assertClosed(program, schedule, gate(TempleGateStatus.INACTIVE, false), ScheduleCloseType.ADMIN_SUSPENDED);
	}

	@Test
	void deletedScheduleIsClosed() {
		Program program = activeProgram();
		ProgramSchedule schedule = schedule(program);
		schedule.markDeleted(OPERATOR_UUID);

		assertClosed(program, schedule, gate(TempleGateStatus.ACTIVE, false), ScheduleCloseType.SCHEDULE_DELETED);
	}

	private static void assertClosed(Program program, ProgramSchedule schedule, TempleGate gate,
		ScheduleCloseType closeType) {
		assertThat(ScheduleSale.of(program, schedule, gate)).isEqualTo(new ScheduleSale(false, closeType));
	}

	private static Program activeProgram() {
		Program program = Program.builder()
			.templeUuid(TEMPLE_UUID)
			.name("템플스테이")
			.category(ProgramCategory.TEMPLE_STAY)
			.adultPrice(30000)
			.youthPrice(20000)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID)
			.build();
		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID);
		ReflectionTestUtils.setField(program, "adminSuspended", false);
		return program;
	}

	private static ProgramSchedule schedule(Program program) {
		LocalDate day = LocalDate.of(2027, 1, 10);
		return ProgramSchedule.builder()
			.program(program)
			.slot(ScheduleSlot.of(day, day, LocalTime.of(9, 0), LocalTime.of(12, 0)))
			.maxCapacity(10)
			.createdBy(OPERATOR_UUID)
			.build();
	}

	private static TempleGate gate(TempleGateStatus status, boolean statusChanging) {
		return TempleGate.of(TEMPLE_UUID, "사찰", status, statusChanging, 30, 1);
	}
}
