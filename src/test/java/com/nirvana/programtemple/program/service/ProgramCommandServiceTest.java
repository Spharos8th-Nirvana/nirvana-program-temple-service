package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.CommonErrorCode;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.client.ActiveCancellationPolicy;
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

@ExtendWith(MockitoExtension.class)
class ProgramCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID TEMPLE_UUID = UUID.randomUUID();
	private static final ActiveCancellationPolicy ACTIVE_POLICY = new ActiveCancellationPolicy("policy-1", 1,
		List.of(new ActiveCancellationPolicy.Rule(7, 100)));

	@Mock
	private ProgramRepository programRepository;

	@Mock
	private ProgramScheduleRepository scheduleRepository;

	@Mock
	private ProgramTimetableRepository timetableRepository;

	@Mock
	private ProgramReader programReader;

	@Mock
	private TempleClient templeClient;

	@Mock
	private OperatorPermissionChecker permissionChecker;

	@Mock
	private ScheduleBookingClient bookingClient;

	@Mock
	private ScheduleSaleTracker saleTracker;

	@Mock
	private ProgramEventRecorder eventRecorder;

	@Mock
	private ProgramMediaRepository mediaRepository;

	@Mock
	private ProgramImageCommandService imageCommandService;

	@InjectMocks
	private ProgramCommandService programCommandService;

	@Test
	void createProgram_savesWhenTempleCanHostPrograms() {
		given(templeClient.canHostPrograms(TEMPLE_UUID)).willReturn(true);
		given(templeClient.getActiveCancellationPolicy(TEMPLE_UUID)).willReturn(Optional.of(ACTIVE_POLICY));
		given(programRepository.save(any(Program.class))).willAnswer(invocation -> invocation.getArgument(0));

		ProgramManagementResponse response = programCommandService.createProgram(createRequest(), OPERATOR_UUID);

		assertThat(response.templeUuid()).isEqualTo(TEMPLE_UUID.toString());
		assertThat(response.status()).isEqualTo(ProgramStatus.SUSPENDED);
	}

	// PRG-P-021: 활성 취소·환불 정책이 없는 사찰은 프로그램을 등록할 수 없다
	@Test
	void createProgram_rejectsTempleWithoutActiveCancellationPolicy() {
		given(templeClient.canHostPrograms(TEMPLE_UUID)).willReturn(true);
		given(templeClient.getActiveCancellationPolicy(TEMPLE_UUID)).willReturn(Optional.empty());

		assertThatThrownBy(() -> programCommandService.createProgram(createRequest(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.CANCELLATION_POLICY_REQUIRED);
		verify(programRepository, never()).save(any());
	}

	@Test
	void createProgram_rejectsUnavailableTemple() {
		given(templeClient.canHostPrograms(TEMPLE_UUID)).willReturn(false);

		assertThatThrownBy(() -> programCommandService.createProgram(createRequest(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.TEMPLE_NOT_AVAILABLE);
		verify(programRepository, never()).save(any());
	}

	@Test
	void createProgram_rejectsOperatorOfAnotherTemple() {
		given(templeClient.canHostPrograms(TEMPLE_UUID)).willReturn(true);
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.PROGRAM_CREATE);

		assertThatThrownBy(() -> programCommandService.createProgram(createRequest(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
		verify(programRepository, never()).save(any());
	}

	@Test
	void deleteProgram_checksProgramUpdatePermissionOfItsTemple() {
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.PROGRAM_UPDATE);

		assertThatThrownBy(() -> programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
		assertThat(program.getDeletedAt()).isNull();
	}

	@Test
	void deleteProgram_rejectedWhileSchedulesRemain() {
		Program program = givenProgram();
		given(scheduleRepository.existsByProgram(program)).willReturn(true);

		assertThatThrownBy(() -> programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_HAS_SCHEDULES);
		verify(programRepository, never()).delete(any(Program.class));
	}

	@Test
	void deleteProgram_removesRowBeforeOpening() {
		Program program = givenProgram();

		programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID);

		verify(bookingClient, never()).hasProgramBookingHistory(any());
		verify(eventRecorder).recordProgramStatusChanged(program);
		verify(timetableRepository).deleteAllByProgramId(program.getId());
		verify(imageCommandService).detachAll(program, OPERATOR_UUID);
		verify(programRepository).delete(program);
		assertThat(program.getDeletedAt()).isNotNull();
	}

	@Test
	void deleteProgram_suspendsWhenBookingHistoryExists() {
		Program program = givenProgram();
		ReflectionTestUtils.setField(program, "openedAt", UtcDateTimes.now().minusDays(1));
		given(bookingClient.hasProgramBookingHistory(any())).willReturn(true);

		programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID);

		assertSuspendedInsteadOfDeleted(program);
	}

	@Test
	void deleteProgram_suspendsMoreThanAWeekAfterOpening() {
		Program program = givenProgram();
		ReflectionTestUtils.setField(program, "openedAt", UtcDateTimes.now().minusDays(8));

		programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID);

		assertSuspendedInsteadOfDeleted(program);
	}

	@Test
	void deleteProgram_suspendsWhenOldDeletedScheduleRowsRemain() {
		Program program = givenProgram();
		given(scheduleRepository.countAllRowsOfProgram(any())).willReturn(1L);

		programCommandService.deleteProgram(UUID.randomUUID(), OPERATOR_UUID);

		assertSuspendedInsteadOfDeleted(program);
	}

	private Program givenProgram() {
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		return program;
	}

	private void assertSuspendedInsteadOfDeleted(Program program) {
		assertThat(program.getStatus()).isEqualTo(ProgramStatus.SUSPENDED);
		assertThat(program.getDeletedAt()).isNull();
		verify(programRepository, never()).delete(any(Program.class));
		verify(eventRecorder).recordProgramStatusChanged(program);
	}

	@Test
	void updateProgram_rejectsNightsThatCutOffTimetableDays() {
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(timetableRepository.findMaxDayNo(program)).willReturn(2);
		UpdateProgramRequest request = new UpdateProgramRequest(null, null, null, null, null, 0, null, null, null,
			null, null, null, null, null, null, null);

		assertThatThrownBy(() -> programCommandService.updateProgram(UUID.randomUUID(), request, OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.INVALID_TIMETABLE);
		assertThat(program.getNights()).isZero();
	}

	@Test
	void updateProgram_rejectsCategoryChangeWhileActiveScheduleExists() {
		Program program = givenProgram();
		given(scheduleRepository.existsLiveNotEndedOfProgram(any(), any())).willReturn(true);

		assertThatThrownBy(() -> programCommandService.updateProgram(UUID.randomUUID(),
			categoryRequest(ProgramCategory.TEMPLE_FOOD), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_CATEGORY_LOCKED);
		assertThat(program.getCategory()).isEqualTo(ProgramCategory.TEMPLE_STAY);
	}

	@Test
	void updateProgram_changesCategoryWithoutActiveSchedule() {
		Program program = givenProgram();

		programCommandService.updateProgram(UUID.randomUUID(), categoryRequest(ProgramCategory.OTHER),
			OPERATOR_UUID);

		assertThat(program.getCategory()).isEqualTo(ProgramCategory.OTHER);
	}

	@Test
	void updateProgram_sameCategoryPassesEvenWithActiveSchedule() {
		givenProgram();

		programCommandService.updateProgram(UUID.randomUUID(), categoryRequest(ProgramCategory.TEMPLE_STAY), OPERATOR_UUID);

		verify(scheduleRepository, never()).existsLiveNotEndedOfProgram(any(), any());
	}

	private static UpdateProgramRequest categoryRequest(ProgramCategory category) {
		return new UpdateProgramRequest(null, category, null, null, null, null, null, null, null, null, null, null,
			null, null, null, null);
	}

	@Test
	void changeProgramStatus_rejectsStoppingActiveProgramWithOngoingBookings() {
		UUID programUuid = UUID.randomUUID();
		Program program = activeProgram();
		given(programReader.getProgram(programUuid)).willReturn(program);
		given(bookingClient.hasOngoingBookings(programUuid)).willReturn(true);

		assertThatThrownBy(() -> programCommandService.changeProgramStatus(programUuid,
			new ChangeProgramStatusRequest(ProgramStatus.SUSPENDED), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_HAS_ONGOING_BOOKINGS);
		assertThat(program.getStatus()).isEqualTo(ProgramStatus.ACTIVE);
	}

	@Test
	void changeProgramStatus_stopsActiveProgramWithoutOngoingBookings() {
		UUID programUuid = UUID.randomUUID();
		Program program = activeProgram();
		given(programReader.getProgram(programUuid)).willReturn(program);
		given(bookingClient.hasOngoingBookings(programUuid)).willReturn(false);

		programCommandService.changeProgramStatus(programUuid, new ChangeProgramStatusRequest(ProgramStatus.SUSPENDED),
			OPERATOR_UUID);

		assertThat(program.getStatus()).isEqualTo(ProgramStatus.SUSPENDED);
		verify(saleTracker).publishChanges(any());
		verify(eventRecorder).recordProgramStatusChanged(program);
	}

	@Test
	void changeProgramStatus_startingSaleDoesNotAskBookings() {
		UUID programUuid = UUID.randomUUID();
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		given(programReader.getProgram(programUuid)).willReturn(program);
		given(mediaRepository.existsByProgram(program)).willReturn(true);

		programCommandService.changeProgramStatus(programUuid, new ChangeProgramStatusRequest(ProgramStatus.ACTIVE),
			OPERATOR_UUID);

		assertThat(program.getStatus()).isEqualTo(ProgramStatus.ACTIVE);
		verify(bookingClient, never()).hasOngoingBookings(any());
	}

	@Test
	void changeProgramStatus_rejectsStartingSaleWithoutImage() {
		UUID programUuid = UUID.randomUUID();
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		given(programReader.getProgram(programUuid)).willReturn(program);

		assertThatThrownBy(() -> programCommandService.changeProgramStatus(programUuid,
			new ChangeProgramStatusRequest(ProgramStatus.ACTIVE), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_IMAGE_REQUIRED);
		assertThat(program.getStatus()).isEqualTo(ProgramStatus.SUSPENDED);
	}

	@Test
	void submitProgram_passesWhenProgramHasImage() {
		Program program = givenProgram();
		given(mediaRepository.existsByProgram(program)).willReturn(true);

		programCommandService.submitProgram(UUID.randomUUID(), OPERATOR_UUID);

		assertThat(program.getStatus()).isEqualTo(ProgramStatus.SUSPENDED);
	}

	@Test
	void submitProgram_rejectsProgramWithoutImage() {
		givenProgram();

		assertThatThrownBy(() -> programCommandService.submitProgram(UUID.randomUUID(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.PROGRAM_IMAGE_REQUIRED);
	}

	@Test
	void submitProgram_checksProgramUpdatePermission() {
		givenProgram();
		willThrow(new BusinessException(CommonErrorCode.FORBIDDEN))
			.given(permissionChecker).check(OPERATOR_UUID, TEMPLE_UUID, OperatorAction.PROGRAM_UPDATE);

		assertThatThrownBy(() -> programCommandService.submitProgram(UUID.randomUUID(), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(CommonErrorCode.FORBIDDEN);
		verify(mediaRepository, never()).existsByProgram(any());
	}

	private static Program activeProgram() {
		Program program = createRequest().toEntity(OPERATOR_UUID.toString());
		program.changeStatus(ProgramStatus.ACTIVE, OPERATOR_UUID.toString());
		return program;
	}

	private static CreateProgramRequest createRequest() {
		return new CreateProgramRequest(TEMPLE_UUID, "템플스테이", ProgramCategory.TEMPLE_STAY, null, 30000, 20000, null,
			null, null, null, null, null, "이용규칙", null, null, null);
	}
}
