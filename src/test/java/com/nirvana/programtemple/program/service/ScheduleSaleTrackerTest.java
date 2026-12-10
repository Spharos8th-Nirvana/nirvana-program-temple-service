package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.entity.ScheduleCloseType;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.entity.TempleGateStatus;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

@ExtendWith(MockitoExtension.class)
class ScheduleSaleTrackerTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final String OPERATOR_UUID = UUID.randomUUID().toString();

	@Mock
	private TempleGateRepository gateRepository;

	@Mock
	private ProgramScheduleRepository scheduleRepository;

	@Mock
	private ProgramEventRecorder eventRecorder;

	@InjectMocks
	private ScheduleSaleTracker tracker;

	private final Program program = Program.builder()
		.templeUuid(TEMPLE_UUID)
		.name("템플스테이")
		.category(ProgramCategory.TEMPLE_STAY)
		.adultPrice(30000)
		.youthPrice(20000)
		.rules("이용규칙")
		.createdBy(OPERATOR_UUID)
		.build();

	// 프로그램을 판매 중지하면 팔리던 회차는 닫히고 saleVersion 이 오른다. 이미 닫힌 회차는 그대로
	@Test
	void stoppingProgramClosesOnlyOpenSchedules() {
		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID);
		ProgramSchedule open = schedule();
		ProgramSchedule suspended = schedule();
		suspended.changeStatus(ProgramScheduleStatus.SUSPENDED, OPERATOR_UUID);
		given(gateRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(activeGate()));
		given(scheduleRepository.findNotEndedOfProgram(any(), any())).willReturn(List.of(open, suspended));

		Map<ProgramSchedule, ScheduleSale> before = tracker.captureProgram(program);
		program.changeStatus(ProgramStatus.SUSPENDED, OPERATOR_UUID);
		tracker.publishChanges(before);

		assertThat(open.getSaleVersion()).isEqualTo(2);
		verify(eventRecorder).recordScheduleSaleStatusChanged(open,
			new ScheduleSale(false, ScheduleCloseType.PROGRAM_SUSPENDED));
		assertThat(suspended.getSaleVersion()).isEqualTo(1);
		verify(eventRecorder, never()).recordScheduleSaleStatusChanged(eq(suspended), any());
	}

	// 다른 사유가 남아 있으면 하나가 풀려도 열리지 않아 이벤트가 없다
	@Test
	void noEventWhenAnotherReasonKeepsScheduleClosed() {
		ProgramSchedule schedule = schedule();
		given(gateRepository.findById(TEMPLE_UUID)).willReturn(Optional.of(activeGate()));

		Map<ProgramSchedule, ScheduleSale> before = tracker.captureOne(schedule);
		schedule.changeStatus(ProgramScheduleStatus.SUSPENDED, OPERATOR_UUID);
		schedule.changeStatus(ProgramScheduleStatus.ACTIVE, OPERATOR_UUID);
		tracker.publishChanges(before);

		assertThat(schedule.getSaleVersion()).isEqualTo(1);
		verify(eventRecorder, never()).recordScheduleSaleStatusChanged(any(), any());
	}

	private ProgramSchedule schedule() {
		LocalDate day = LocalDate.of(2027, 1, 10);
		return ProgramSchedule.builder()
			.program(program)
			.slot(ScheduleSlot.of(day, day, LocalTime.of(9, 0), LocalTime.of(12, 0)))
			.maxCapacity(10)
			.createdBy(OPERATOR_UUID)
			.build();
	}

	private static TempleGate activeGate() {
		return TempleGate.of(TEMPLE_UUID, "사찰", TempleGateStatus.ACTIVE, false, 30, 1);
	}
}
