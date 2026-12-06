package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

@ExtendWith(MockitoExtension.class)
class ProgramScheduleCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final LocalDate DAY = LocalDate.of(2027, 1, 10);
	private static final LocalTime TWO_PM = LocalTime.of(14, 0);
	private static final LocalTime SIX_PM = LocalTime.of(18, 0);

	@Mock
	private ProgramScheduleRepository scheduleRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private ScheduleBookingClient bookingClient;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@InjectMocks
	private ProgramScheduleCommandService scheduleCommandService;

	private final Program program = Program.builder()
		.templeUuid(UUID.randomUUID().toString())
		.name("템플스테이")
		.category(ProgramCategory.DAY)
		.adultPrice(30000)
		.youthPrice(20000)
		.rules("이용규칙")
		.createdBy(OPERATOR_UUID.toString())
		.build();

	@Test
	void createSchedule_savesWhenSlotIsFree() {
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.existsByProgramAndSlotLock(program, "2027-01-10T14:00:00")).willReturn(false);
		given(scheduleRepository.save(any(ProgramSchedule.class))).willAnswer(invocation -> invocation.getArgument(0));

		ProgramScheduleResponse response = scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20), OPERATOR_UUID);

		assertThat(response.startTime()).isEqualTo(TWO_PM);
		assertThat(response.maxCapacity()).isEqualTo(20);
	}

	@Test
	void createSchedule_rejectsOperatorOfAnotherTemple() {
		given(programReader.getProgram(any())).willReturn(program);
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN)).given(permissionChecker)
			.check(OPERATOR_UUID, UUID.fromString(program.getTempleUuid()), OperatorAction.SCHEDULE_CREATE);

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
		verify(scheduleRepository, never()).save(any());
	}

	// [12/6 수연] 회차 삭제는 scheduleUpdate 권한으로 본다
	@Test
	void deleteSchedule_checksScheduleUpdatePermission() {
		given(programReader.getProgram(any())).willReturn(program);
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN)).given(permissionChecker)
			.check(OPERATOR_UUID, UUID.fromString(program.getTempleUuid()), OperatorAction.SCHEDULE_UPDATE);

		assertThatThrownBy(() -> scheduleCommandService.deleteSchedule(UUID.randomUUID(), UUID.randomUUID(),
			OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
		verify(bookingClient, never()).hasBookings(any());
	}

	@Test
	void createSchedule_rejectsDuplicatedSlot() {
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.existsByProgramAndSlotLock(any(), anyString())).willReturn(true);

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_SLOT_DUPLICATED);
		verify(scheduleRepository, never()).save(any());
	}

	@Test
	void updateSchedule_skipsSlotCheckWhenStartUnchanged() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));

		ProgramScheduleResponse response = scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(null, null, null, LocalTime.of(17, 0), 30), OPERATOR_UUID);

		assertThat(response.endTime()).isEqualTo(LocalTime.of(17, 0));
		assertThat(response.maxCapacity()).isEqualTo(30);
		verify(scheduleRepository, never()).existsByProgramAndSlotLock(any(), anyString());
	}

	@Test
	void createSchedule_rejectsPastStart() {
		given(programReader.getProgram(any())).willReturn(program);
		LocalDate past = LocalDate.of(2020, 1, 10);

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(past, past, TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_IN_PAST);
		verify(scheduleRepository, never()).save(any());
	}

	@Test
	void updateSchedule_blockedWhenBookingsExist() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(bookingClient.hasBookings(any())).willReturn(true);

		assertThatThrownBy(() -> scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(null, null, null, null, 30), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		assertThat(schedule.getMaxCapacity()).isEqualTo(20);
	}

	@Test
	void deleteSchedule_blockedWhenBookingsExist() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(bookingClient.hasBookings(any())).willReturn(true);

		assertThatThrownBy(() -> scheduleCommandService.deleteSchedule(UUID.randomUUID(), UUID.randomUUID(),
			OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		assertThat(schedule.getDeletedAt()).isNull();
	}
}
