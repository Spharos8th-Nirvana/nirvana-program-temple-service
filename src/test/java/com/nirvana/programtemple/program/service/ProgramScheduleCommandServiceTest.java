package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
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
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.CreateRecurringSchedulesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.RecurringSchedulesResponse;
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

	@Mock
	private ConcurrentCapacityValidator capacityValidator;

	@Mock
	private ScheduleSaleTracker saleTracker;

	@Mock
	private ProgramEventRecorder eventRecorder;

	@InjectMocks
	private ProgramScheduleCommandService scheduleCommandService;

	private final Program program = Program.builder()
		.templeUuid(UUID.randomUUID().toString())
		.name("템플스테이")
		.category(ProgramCategory.TEMPLE_STAY)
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
		verify(eventRecorder).recordScheduleCreated(any(ProgramSchedule.class), any());
		verify(eventRecorder).recordScheduleUpserted(any(ProgramSchedule.class));
	}

	// PRG-S-004: 회차의 박수는 프로그램의 박수와 같아야 한다 (12/10 결정)
	@ParameterizedTest
	@CsvSource({"0,1", "1,0", "1,2"})
	void createSchedule_rejectsNightsThatDoNotMatchProgram(int programNights, int nights) {
		Program target = Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("프로그램")
			.category(ProgramCategory.TEMPLE_STAY)
			.nights(programNights)
			.adultPrice(30000)
			.youthPrice(20000)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID.toString())
			.build();
		given(programReader.getProgram(any())).willReturn(target);

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY.plusDays(nights), TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_NIGHTS_MISMATCH);
		verify(scheduleRepository, never()).save(any());
	}

	@Test
	void createSchedule_allowsNightsEqualToProgramNights() {
		Program target = Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("프로그램")
			.category(ProgramCategory.OTHER)
			.nights(2)
			.adultPrice(30000)
			.youthPrice(20000)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID.toString())
			.build();
		given(programReader.getProgram(any())).willReturn(target);
		given(scheduleRepository.save(any(ProgramSchedule.class))).willAnswer(invocation -> invocation.getArgument(0));

		ProgramScheduleResponse response = scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY.plusDays(2), TWO_PM, SIX_PM, 20), OPERATOR_UUID);

		assertThat(response.maxCapacity()).isEqualTo(20);
	}

	@Test
	void createSchedule_rejectsWhenTempleCapacityExceeded() {
		given(programReader.getProgram(any())).willReturn(program);
		willThrow(new BusinessException(ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED))
			.given(capacityValidator).validate(eq(program.getTempleUuid()), anyList());

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED);
		verify(scheduleRepository, never()).save(any());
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
	void updateSchedule_blocksCapacityReductionWhenBookingsExist() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(bookingClient.hasBookings(any())).willReturn(true);

		assertThatThrownBy(() -> scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(null, null, null, null, 10), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		assertThat(schedule.getMaxCapacity()).isEqualTo(20);
	}

	@Test
	void updateSchedule_blocksDateChangeWhenBookingsExist() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(bookingClient.hasBookings(any())).willReturn(true);

		LocalDate newDay = DAY.plusDays(1);
		assertThatThrownBy(() -> scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(newDay, newDay, null, null, null), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		assertThat(schedule.getSlot().getOperationStartDate()).isEqualTo(DAY);
	}

	// PRG-S-008·009: 예약이 있어도 정원 증가와 시간 변경은 된다
	@Test
	void updateSchedule_allowsCapacityIncreaseAndTimeChangeWhenBookingsExist() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(scheduleRepository.existsByProgramAndSlotLock(any(), anyString())).willReturn(false);


		ProgramScheduleResponse response = scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(null, null, LocalTime.of(15, 0), null, 30), OPERATOR_UUID);

		assertThat(response.maxCapacity()).isEqualTo(30);
		assertThat(response.startTime()).isEqualTo(LocalTime.of(15, 0));
		verify(eventRecorder).recordScheduleCapacityChanged(schedule);
		// 정원 증가·시간 변경은 예약 여부를 묻지 않는다
		verify(bookingClient, never()).hasBookings(any());
	}

	// 예약이 없는 회차의 날짜 변경: ScheduleUpdated 한 건만 보내고 정원 변경 이벤트는 생략한다
	@Test
	void updateSchedule_recordsScheduleUpdatedOnlyWhenDateChanges() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(scheduleRepository.existsByProgramAndSlotLock(any(), anyString())).willReturn(false);

		LocalDate newDay = DAY.plusDays(1);
		scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(newDay, newDay, null, null, 30), OPERATOR_UUID);

		verify(eventRecorder).recordScheduleUpdated(eq(schedule), any());
		verify(eventRecorder, never()).recordScheduleCapacityChanged(any());
		verify(eventRecorder).recordScheduleUpserted(schedule);
	}

	@Test
	void updateSchedule_recordsNoReservationEventWhenOnlyTimeChanges() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		given(scheduleRepository.existsByProgramAndSlotLock(any(), anyString())).willReturn(false);

		scheduleCommandService.updateSchedule(UUID.randomUUID(), UUID.randomUUID(),
			new UpdateProgramScheduleRequest(null, null, LocalTime.of(15, 0), null, null), OPERATOR_UUID);

		verify(eventRecorder, never()).recordScheduleUpdated(any(), any());
		verify(eventRecorder, never()).recordScheduleCapacityChanged(any());
		verify(eventRecorder).recordScheduleUpserted(schedule);
	}

	@Test
	void deleteSchedule_removesRowBeforeProgramOpens() {
		ProgramSchedule schedule = givenSchedule();

		scheduleCommandService.deleteSchedule(UUID.randomUUID(), UUID.randomUUID(), OPERATOR_UUID);

		verify(bookingClient, never()).hasBookingHistory(any());
		verify(eventRecorder).recordScheduleUpserted(schedule);
		verify(scheduleRepository).delete(schedule);
		assertThat(schedule.getDeletedAt()).isNotNull();
	}

	@Test
	void deleteSchedule_removesRowWithinAWeekAfterOpeningWithoutBookingHistory() {
		ReflectionTestUtils.setField(program, "openedAt", UtcDateTimes.now().minusDays(7).plusHours(1));
		ProgramSchedule schedule = givenSchedule();
		given(bookingClient.hasBookingHistory(any())).willReturn(false);

		scheduleCommandService.deleteSchedule(UUID.randomUUID(), UUID.randomUUID(), OPERATOR_UUID);

		verify(scheduleRepository).delete(schedule);
	}

	@Test
	void deleteSchedule_rejectedWhenBookingHistoryExists() {
		ReflectionTestUtils.setField(program, "openedAt", UtcDateTimes.now().minusDays(1));
		ProgramSchedule schedule = givenSchedule();
		given(bookingClient.hasBookingHistory(any())).willReturn(true);

		assertDeleteRejected(schedule, ProgramErrorCode.SCHEDULE_HAS_BOOKING_HISTORY);
	}

	@Test
	void deleteSchedule_rejectedMoreThanAWeekAfterOpening() {
		ReflectionTestUtils.setField(program, "openedAt", UtcDateTimes.now().minusDays(8));
		ProgramSchedule schedule = givenSchedule();
		given(bookingClient.hasBookingHistory(any())).willReturn(false);

		assertDeleteRejected(schedule, ProgramErrorCode.SCHEDULE_DELETE_PERIOD_PASSED);
	}

	private ProgramSchedule givenSchedule() {
		ProgramSchedule schedule = new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20)
			.toEntity(program, OPERATOR_UUID.toString());
		given(programReader.getProgram(any())).willReturn(program);
		given(scheduleRepository.findByUuidAndProgram(anyString(), any())).willReturn(Optional.of(schedule));
		return schedule;
	}

	private void assertDeleteRejected(ProgramSchedule schedule, ProgramErrorCode expected) {
		assertThatThrownBy(() -> scheduleCommandService.deleteSchedule(UUID.randomUUID(), UUID.randomUUID(),
			OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
		assertThat(schedule.getDeletedAt()).isNull();
		verify(scheduleRepository, never()).delete(any());
	}

	// 2027-01-01(금)부터 01-29까지 매주 금요일 → 1/1, 1/8, 1/15, 1/22, 1/29. 1/8 은 이미 있어서 건너뛴다
	@Test
	void createRecurringSchedules_createsEachWeekdayAndSkipsExistingSlot() {
		// 1박 회차는 1박으로 등록한 프로그램에서만 열 수 있다 (PRG-S-004)
		Program overnight = Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("템플스테이")
			.category(ProgramCategory.TEMPLE_STAY)
			.nights(1)
			.adultPrice(30000)
			.youthPrice(20000)
			.rules("이용규칙")
			.createdBy(OPERATOR_UUID.toString())
			.build();
		given(programReader.getProgram(any())).willReturn(overnight);
		given(scheduleRepository.existsByProgramAndSlotLock(any(), anyString()))
			.willAnswer(invocation -> "2027-01-08T14:00:00".equals(invocation.getArgument(1)));
		given(scheduleRepository.saveAll(anyList())).willAnswer(invocation -> invocation.getArgument(0));

		RecurringSchedulesResponse response = scheduleCommandService.createRecurringSchedules(UUID.randomUUID(),
			new CreateRecurringSchedulesRequest(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2), TWO_PM, SIX_PM,
				20, Set.of(DayOfWeek.FRIDAY), LocalDate.of(2027, 1, 29)),
			OPERATOR_UUID);

		assertThat(response.created()).extracting(ProgramScheduleResponse::operationStartDate)
			.containsExactly(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 15), LocalDate.of(2027, 1, 22),
				LocalDate.of(2027, 1, 29));
		// 1박 회차라 퇴실일은 입실일 다음 날
		assertThat(response.created()).extracting(ProgramScheduleResponse::operationEndDate)
			.contains(LocalDate.of(2027, 1, 16));
		assertThat(response.skippedDates()).containsExactly(LocalDate.of(2027, 1, 8));
	}

	@Test
	void createRecurringSchedules_rejectsMoreThanLimit() {
		given(programReader.getProgram(any())).willReturn(program);

		assertThatThrownBy(() -> scheduleCommandService.createRecurringSchedules(UUID.randomUUID(),
			new CreateRecurringSchedulesRequest(DAY, DAY, TWO_PM, SIX_PM, 20, EnumSet.allOf(DayOfWeek.class),
				DAY.plusDays(CreateRecurringSchedulesRequest.MAX_OCCURRENCES)),
			OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.TOO_MANY_RECURRING_SCHEDULES);
		verify(scheduleRepository, never()).saveAll(anyList());
	}

	@Test
	void createSchedule_rejectsStartDateOutsideProgramPeriod() {
		Program periodProgram = Program.builder()
			.templeUuid(UUID.randomUUID().toString())
			.name("겨울 템플스테이")
			.category(ProgramCategory.TEMPLE_STAY)
			.adultPrice(60000)
			.youthPrice(40000)
			.rules("이용규칙")
			.startDate(LocalDate.of(2027, 1, 1))
			.endDate(LocalDate.of(2027, 1, 5))
			.createdBy(OPERATOR_UUID.toString())
			.build();
		given(programReader.getProgram(any())).willReturn(periodProgram);

		assertThatThrownBy(() -> scheduleCommandService.createSchedule(UUID.randomUUID(),
			new CreateProgramScheduleRequest(DAY, DAY, TWO_PM, SIX_PM, 20), OPERATOR_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.SCHEDULE_OUT_OF_PROGRAM_PERIOD);
		verify(scheduleRepository, never()).save(any());
	}
}
