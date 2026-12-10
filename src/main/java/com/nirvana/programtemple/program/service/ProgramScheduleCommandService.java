package com.nirvana.programtemple.program.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ChangeProgramScheduleStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.CreateRecurringSchedulesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.RecurringSchedulesResponse;
import com.nirvana.programtemple.program.entity.HardDeleteWindow;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

import lombok.RequiredArgsConstructor;

// 회차 등록·수정·상태 변경·삭제
// 판매 중인 회차는 사찰 동시간 최대 수용 인원을 넘지 않아야 한다 (ConcurrentCapacityValidator, #22)
// [권한] 쓰기 작업은 OperatorPermissionChecker 로 프로그램의 사찰 기준 권한을 확인한다. 지금은 사찰 등록자(OWNER)만 통과 (#24)
// 변경마다 같은 트랜잭션의 outboxEvents 에 예약용(ScheduleCreated·ScheduleCapacityChanged·ScheduleSaleStatusChanged, #23)과
// 화면용(ScheduleUpserted, #55) 이벤트를 저장한다
@Service
@RequiredArgsConstructor
public class ProgramScheduleCommandService {

	private final ProgramScheduleRepository scheduleRepository;
	private final ProgramReader programReader;
	private final OperatorPermissionChecker permissionChecker;
	private final ScheduleBookingClient bookingClient;
	private final ConcurrentCapacityValidator capacityValidator;
	private final ScheduleSaleTracker saleTracker;
	private final ProgramEventRecorder eventRecorder;

	@ProgramTransactional
	public ProgramScheduleResponse createSchedule(UUID programUuid, CreateProgramScheduleRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_CREATE);
		ProgramSchedule schedule = request.toEntity(program, operatorUuid.toString());
		validateNotPast(schedule.getSlot());
		validateInProgramPeriod(program, schedule.getSlot());
		validateNightsByCategory(program, schedule.getSlot().nights());
		validateSlotAvailable(program, schedule.getSlotLock());
		capacityValidator.validate(program.getTempleUuid(), List.of(schedule));
		ProgramSchedule saved = scheduleRepository.save(schedule);
		recordCreated(saved);
		return ProgramScheduleResponse.from(saved);
	}

	// 반복 등록 (와이어프레임 Op4). 같은 시작 시각 회차가 이미 있거나 지난 시각인 날은 건너뛴다
	// 운영 기간을 벗어나는 날이 하나라도 있으면 전부 만들지 않는다 (반복 종료일을 잘못 고른 것으로 본다)
	@ProgramTransactional
	public RecurringSchedulesResponse createRecurringSchedules(UUID programUuid,
		CreateRecurringSchedulesRequest request, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_CREATE);
		validateNightsByCategory(program, request.nights());
		List<LocalDate> startDates = request.startDates();
		if (startDates.size() > CreateRecurringSchedulesRequest.MAX_OCCURRENCES) {
			throw new BusinessException(ProgramErrorCode.TOO_MANY_RECURRING_SCHEDULES);
		}

		List<ProgramSchedule> toCreate = new ArrayList<>();
		List<LocalDate> skippedDates = new ArrayList<>();
		for (LocalDate startDate : startDates) {
			ScheduleSlot slot = ScheduleSlot.of(startDate, startDate.plusDays(request.nights()),
				request.startTime(), request.endTime());
			validateInProgramPeriod(program, slot);
			if (slot.startsBefore(KstDateTimes.now())
				|| scheduleRepository.existsByProgramAndSlotLock(program, slot.toSlotLock())) {
				skippedDates.add(startDate);
				continue;
			}
			toCreate.add(ProgramSchedule.builder()
				.program(program)
				.slot(slot)
				.maxCapacity(request.maxCapacity())
				.createdBy(operatorUuid.toString())
				.build());
		}
		// [임의] 한도를 넘는 날이 하나라도 있으면 전부 만들지 않는다 (어느 날이 넘는지 고르게 하지 않는다)
		capacityValidator.validate(program.getTempleUuid(), toCreate);
		List<ProgramSchedule> saved = scheduleRepository.saveAll(toCreate);
		saved.forEach(this::recordCreated);
		List<ProgramScheduleResponse> created = saved.stream()
			.map(ProgramScheduleResponse::from)
			.toList();
		return new RecurringSchedulesResponse(created, skippedDates);
	}

	// 예약이 있는 회차는 날짜를 바꾸거나 정원을 줄일 수 없다. 정원 증가와 시간 변경은 할 수 있다 (PRG-S-008·009, 12/02·12/07 결정)
	@ProgramTransactional
	public ProgramScheduleResponse updateSchedule(UUID programUuid, UUID scheduleUuid,
		UpdateProgramScheduleRequest request, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);

		ScheduleSlot newSlot = request.applyTo(schedule.getSlot());
		validateBookedScheduleChange(schedule, scheduleUuid, newSlot, request.maxCapacity());
		if (!newSlot.equals(schedule.getSlot())) {
			validateNotPast(newSlot);
			validateInProgramPeriod(program, newSlot);
			validateNightsByCategory(program, newSlot.nights());
		}
		if (!newSlot.toSlotLock().equals(schedule.getSlotLock())) {
			validateSlotAvailable(program, newSlot.toSlotLock());
		}
		Integer previousCapacity = schedule.getMaxCapacity();
		boolean dateChanged = isDateChanged(schedule.getSlot(), newSlot);
		schedule.update(newSlot, request.maxCapacity(), operatorUuid.toString());
		// 바뀐 날짜·정원으로 다시 합산한다. 넘으면 예외로 트랜잭션이 되돌아간다
		if (schedule.getStatus().isSellable()) {
			capacityValidator.validate(program.getTempleUuid(), List.of(schedule));
		}
		// 날짜가 바뀌면 ScheduleUpdated 가 정원도 담고 있어 정원 변경 이벤트는 따로 보내지 않는다. 시간만 바뀌면 예약용 이벤트는 없다
		if (dateChanged) {
			eventRecorder.recordScheduleUpdated(schedule, saleTracker.current(schedule));
		} else if (!schedule.getMaxCapacity().equals(previousCapacity)) {
			eventRecorder.recordScheduleCapacityChanged(schedule);
		}
		eventRecorder.recordScheduleUpserted(schedule);
		return ProgramScheduleResponse.from(schedule);
	}

	private static boolean isDateChanged(ScheduleSlot current, ScheduleSlot changed) {
		return !current.getOperationStartDate().equals(changed.getOperationStartDate())
			|| !current.getOperationEndDate().equals(changed.getOperationEndDate());
	}

	// 판매 상태 변경은 예약이 있어도 할 수 있다. 이미 시작된 예약은 끝까지 진행된다 (정책 11/23)
	@ProgramTransactional
	public ProgramScheduleResponse changeScheduleStatus(UUID programUuid, UUID scheduleUuid,
		ChangeProgramScheduleStatusRequest request, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_STATUS_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);
		boolean reopening = !schedule.getStatus().isSellable() && request.status().isSellable();
		Map<ProgramSchedule, ScheduleSale> before = saleTracker.captureOne(schedule);
		schedule.changeStatus(request.status(), operatorUuid.toString());
		// 다시 판매하면 그 시간대 정원 합산에 다시 들어가므로 확인한다
		if (reopening) {
			capacityValidator.validate(program.getTempleUuid(), List.of(schedule));
		}
		saleTracker.publishChanges(before);
		eventRecorder.recordScheduleUpserted(schedule);
		return ProgramScheduleResponse.from(schedule);
	}

	// 예약이 있는 회차는 삭제할 수 없다 (12/02 결정)
	@ProgramTransactional
	// [12/6 수연 '일주일'정책 추가] 오픈 전이거나, 예약 이력이 없고 오픈 후 1주일 이하일 때만 행째 지운다 (결정 0015)
	// 조건을 못 채우면 거절한다. 운영자는 판매 중지(상태 변경)를 쓴다
	public void deleteSchedule(UUID programUuid, UUID scheduleUuid, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);
		validateHardDeletable(schedule, scheduleUuid);
		Map<ProgramSchedule, ScheduleSale> before = saleTracker.captureOne(schedule);
		schedule.markDeleted(operatorUuid.toString());
		saleTracker.publishChanges(before);
		eventRecorder.recordScheduleUpserted(schedule);
		scheduleRepository.delete(schedule);
	}

	// 예약 재고를 만들 ScheduleCreated 와 화면용 ScheduleUpserted (#23, #55)
	private void recordCreated(ProgramSchedule schedule) {
		eventRecorder.recordScheduleCreated(schedule, saleTracker.current(schedule));
		eventRecorder.recordScheduleUpserted(schedule);
	}

	// 회차가 속한 프로그램의 사찰 기준으로 권한을 확인한다
	private void checkPermission(Program program, UUID operatorUuid, OperatorAction action) {
		permissionChecker.check(operatorUuid, UUID.fromString(program.getTempleUuid()), action);
	}

	private ProgramSchedule getSchedule(Program program, UUID scheduleUuid) {
		return scheduleRepository.findByUuidAndProgram(scheduleUuid.toString(), program)
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.SCHEDULE_NOT_FOUND));
	}

	// 지난 시각으로 회차를 열거나 옮길 수 없다 (12/02 결정)
	private void validateNotPast(ScheduleSlot slot) {
		if (slot.startsBefore(KstDateTimes.now())) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_IN_PAST);
		}
	}

	// 회차 입실일은 프로그램 운영 기간 안이어야 한다 (와이어프레임 Op4 논의 3, PRG-P-017 입실일 기준)
	// 프로그램 시작일·종료일이 비어 있으면(상시) 그쪽은 막지 않는다
	private void validateInProgramPeriod(Program program, ScheduleSlot slot) {
		LocalDate startDate = slot.getOperationStartDate();
		boolean beforeStart = program.getStartDate() != null && startDate.isBefore(program.getStartDate());
		boolean afterEnd = program.getEndDate() != null && startDate.isAfter(program.getEndDate());
		if (beforeStart || afterEnd) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_OUT_OF_PROGRAM_PERIOD);
		}
	}

	private void validateHardDeletable(ProgramSchedule schedule, UUID scheduleUuid) {
		LocalDateTime openedAt = schedule.openedAt();
		if (openedAt == null) {
			return;
		}
		if (bookingClient.hasBookingHistory(scheduleUuid)) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_HAS_BOOKING_HISTORY);
		}
		if (!HardDeleteWindow.isOpen(openedAt, UtcDateTimes.now())) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_DELETE_PERIOD_PASSED);
		}
	}

	// 날짜 변경·정원 축소는 예약이 없을 때만 (정원 증가·시간 변경은 예약이 있어도 된다)
	private void validateBookedScheduleChange(ProgramSchedule schedule, UUID scheduleUuid, ScheduleSlot newSlot,
		Integer newCapacity) {
		ScheduleSlot current = schedule.getSlot();
		boolean dateChanged = !newSlot.getOperationStartDate().equals(current.getOperationStartDate())
			|| !newSlot.getOperationEndDate().equals(current.getOperationEndDate());
		boolean capacityReduced = newCapacity != null && newCapacity < schedule.getMaxCapacity();
		if ((dateChanged || capacityReduced) && bookingClient.hasBookings(scheduleUuid)) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		}
	}

	// 당일형은 0박, 숙박형은 1박 이상 회차만 열 수 있다 (PRG-S-004). 체험형·휴식형은 제한하지 않는다 [임의]
	private void validateNightsByCategory(Program program, long nights) {
		ProgramCategory category = program.getCategory();
		boolean mismatch = (category == ProgramCategory.DAY && nights != 0)
			|| (category == ProgramCategory.OVERNIGHT && nights < 1);
		if (mismatch) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_NIGHTS_MISMATCH);
		}
	}

	// DDL UK_programSchedules_slotLock: 같은 프로그램에 같은 시작 시각의 회차는 하나만
	private void validateSlotAvailable(Program program, String slotLock) {
		if (scheduleRepository.existsByProgramAndSlotLock(program, slotLock)) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_SLOT_DUPLICATED);
		}
	}
}
