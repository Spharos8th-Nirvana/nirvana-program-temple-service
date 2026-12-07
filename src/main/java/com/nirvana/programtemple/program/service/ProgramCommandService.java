package com.nirvana.programtemple.program.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.client.ScheduleBookingClient;
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.entity.ProgramTimetable;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 등록·수정·상태 변경·삭제
// [권한] 쓰기 작업은 OperatorPermissionChecker 로 프로그램의 사찰 기준 권한을 확인한다. 지금은 사찰 등록자(OWNER)만 통과 (#24)
// [미구현] 변경마다 outboxEvents 에 ProgramUpserted·ProgramStatusChanged 를 같이 저장해야 한다 (Kafka 연결 후)
@Service
@RequiredArgsConstructor
public class ProgramCommandService {

	private final ProgramRepository programRepository;
	private final ProgramScheduleRepository scheduleRepository;
	private final ProgramTimetableRepository timetableRepository;
	private final ProgramReader programReader;
	private final OperatorPermissionChecker permissionChecker;
	private final TempleClient templeClient;
	private final ScheduleBookingClient bookingClient;

	// [미구현] 사찰이 취소·환불 정책을 등록했는지 예약 서비스에 확인해야 한다 (정책은 Booking 소유)
	@ProgramTransactional
	public ProgramManagementResponse createProgram(CreateProgramRequest request, UUID operatorUuid) {
		if (!templeClient.canHostPrograms(request.templeUuid())) {
			throw new BusinessException(ProgramErrorCode.TEMPLE_NOT_AVAILABLE);
		}
		permissionChecker.check(operatorUuid, request.templeUuid(), OperatorAction.PROGRAM_CREATE);
		Program program = programRepository.save(request.toEntity(operatorUuid.toString()));
		// 새 프로그램은 일정표가 없다
		return ProgramManagementResponse.from(program, List.of());
	}

	@ProgramTransactional
	public ProgramManagementResponse updateProgram(UUID programUuid, UpdateProgramRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_UPDATE);
		validateTimetableFitsNights(program, request.nights());
		program.updateInfo(request.toChange(), operatorUuid.toString());
		// 응답에 새 updatedAt 을 담으려고 변경을 바로 내보낸다
		programRepository.flush();
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}

	@ProgramTransactional
	public ProgramManagementResponse changeProgramStatus(UUID programUuid, ChangeProgramStatusRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_STATUS_UPDATE);
		validateNoOngoingBookingsBeforeStopping(program, request.status(), programUuid);
		program.changeStatus(request.status(), operatorUuid.toString());
		programRepository.flush();
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}

	// [임의] 회차가 남아 있으면 삭제를 막는다. 회차를 먼저 지워야 한다
	// 회차 삭제는 예약이 없을 때만 되므로, 결과적으로 예약이 남은 프로그램은 지울 수 없다 (12/02 결정과 일치)
	@ProgramTransactional
	public void deleteProgram(UUID programUuid, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_UPDATE);
		if (scheduleRepository.existsByProgram(program)) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_HAS_SCHEDULES);
		}
		program.delete(operatorUuid.toString());
	}

	// 프로그램이 속한 사찰 기준으로 권한을 확인한다
	private void checkPermission(Program program, UUID operatorUuid, OperatorAction action) {
		permissionChecker.check(operatorUuid, UUID.fromString(program.getTempleUuid()), action);
	}

	// 설계안 5장 6번: 박수를 줄여 일정표에 범위 밖 일차가 남게 되면 거절한다 (일정표를 먼저 고쳐야 한다)
	private void validateTimetableFitsNights(Program program, Integer newNights) {
		if (newNights == null) {
			return;
		}
		Integer maxDayNo = timetableRepository.findMaxDayNo(program);
		if (maxDayNo != null && maxDayNo > ProgramTimetable.lastDayNo(newNights)) {
			throw new BusinessException(ProgramErrorCode.INVALID_TIMETABLE);
		}
	}

	// 판매 중(ACTIVE)인 프로그램을 다른 상태로 바꾸려면 진행 중인 예약이 없어야 한다 (12/07 결정)
	private void validateNoOngoingBookingsBeforeStopping(Program program, ProgramStatus newStatus, UUID programUuid) {
		boolean stopping = program.getStatus() == ProgramStatus.ACTIVE && newStatus != ProgramStatus.ACTIVE;
		if (stopping && bookingClient.hasOngoingBookings(programUuid)) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_HAS_ONGOING_BOOKINGS);
		}
	}
}
