package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ChangeProgramScheduleStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

import lombok.RequiredArgsConstructor;

// 회차 등록·수정·상태 변경·삭제
// [권한] 쓰기 작업은 OperatorPermissionChecker 로 프로그램의 사찰 기준 권한을 확인한다. 지금은 사찰 등록자(OWNER)만 통과 (#24)
// [미구현] 변경마다 outboxEvents 에 ScheduleUpserted·ScheduleSaleChanged 를 같이 저장해야 한다 (Kafka 연결 후)
@Service
@RequiredArgsConstructor
public class ProgramScheduleCommandService {

	private final ProgramScheduleRepository scheduleRepository;
	private final ProgramReader programReader;
	private final OperatorPermissionChecker permissionChecker;
	private final ScheduleBookingClient bookingClient;

	@ProgramTransactional
	public ProgramScheduleResponse createSchedule(UUID programUuid, CreateProgramScheduleRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_CREATE);
		ProgramSchedule schedule = request.toEntity(program, operatorUuid.toString());
		validateNotPast(schedule.getSlot());
		validateSlotAvailable(program, schedule.getSlotLock());
		return ProgramScheduleResponse.from(scheduleRepository.save(schedule));
	}

	// 예약이 있는 회차는 날짜·정원을 바꿀 수 없다 (12/02 결정)
	@ProgramTransactional
	public ProgramScheduleResponse updateSchedule(UUID programUuid, UUID scheduleUuid,
		UpdateProgramScheduleRequest request, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);
		validateNoBookings(scheduleUuid);

		ScheduleSlot newSlot = request.applyTo(schedule.getSlot());
		if (!newSlot.equals(schedule.getSlot())) {
			validateNotPast(newSlot);
		}
		if (!newSlot.toSlotLock().equals(schedule.getSlotLock())) {
			validateSlotAvailable(program, newSlot.toSlotLock());
		}
		schedule.update(newSlot, request.maxCapacity(), operatorUuid.toString());
		return ProgramScheduleResponse.from(schedule);
	}

	// 판매 상태 변경은 예약이 있어도 할 수 있다. 이미 시작된 예약은 끝까지 진행된다 (정책 11/23)
	@ProgramTransactional
	public ProgramScheduleResponse changeScheduleStatus(UUID programUuid, UUID scheduleUuid,
		ChangeProgramScheduleStatusRequest request, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_STATUS_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);
		schedule.changeStatus(request.status(), operatorUuid.toString());
		return ProgramScheduleResponse.from(schedule);
	}

	// 예약이 있는 회차는 삭제할 수 없다 (12/02 결정)
	@ProgramTransactional
	public void deleteSchedule(UUID programUuid, UUID scheduleUuid, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.SCHEDULE_UPDATE);
		ProgramSchedule schedule = getSchedule(program, scheduleUuid);
		validateNoBookings(scheduleUuid);
		schedule.delete(operatorUuid.toString());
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

	private void validateNoBookings(UUID scheduleUuid) {
		if (bookingClient.hasBookings(scheduleUuid)) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_HAS_BOOKINGS);
		}
	}

	// DDL UK_programSchedules_slotLock: 같은 프로그램에 같은 시작 시각의 회차는 하나만
	private void validateSlotAvailable(Program program, String slotLock) {
		if (scheduleRepository.existsByProgramAndSlotLock(program, slotLock)) {
			throw new BusinessException(ProgramErrorCode.SCHEDULE_SLOT_DUPLICATED);
		}
	}
}
