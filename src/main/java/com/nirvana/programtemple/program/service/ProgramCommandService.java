package com.nirvana.programtemple.program.service;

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
import com.nirvana.programtemple.program.client.TempleClient;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.entity.HardDeleteWindow;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramStatus;
import com.nirvana.programtemple.program.entity.ProgramTimetable;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramMediaRepository;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 등록·수정·상태 변경·삭제
// [권한] 쓰기 작업은 OperatorPermissionChecker 로 프로그램의 사찰 기준 권한을 확인한다. 지금은 사찰 등록자(OWNER)만 통과 (#24)
// 변경마다 같은 트랜잭션의 outboxEvents 에 ProgramUpserted·ProgramStatusChanged 를 저장한다 (#55)
// 판매 상태가 바뀌면 소속 회차의 판매 가능 여부도 다시 계산해 ScheduleSaleStatusChanged 를 남긴다 (#23, D-16 A)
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
	private final ScheduleSaleTracker saleTracker;
	private final ProgramEventRecorder eventRecorder;
	private final ProgramMediaRepository mediaRepository;
	private final ProgramImageCommandService imageCommandService;

	// 사찰에 활성 취소·환불 정책이 있어야 프로그램을 등록할 수 있다 (PRG-P-021). 회차 생성은 확인하지 않는다 (PRG-P-022)
	@ProgramTransactional
	public ProgramManagementResponse createProgram(CreateProgramRequest request, UUID operatorUuid) {
		if (!templeClient.canHostPrograms(request.templeUuid())) {
			throw new BusinessException(ProgramErrorCode.TEMPLE_NOT_AVAILABLE);
		}
		permissionChecker.check(operatorUuid, request.templeUuid(), OperatorAction.PROGRAM_CREATE);
		if (templeClient.getActiveCancellationPolicy(request.templeUuid()).isEmpty()) {
			throw new BusinessException(ProgramErrorCode.CANCELLATION_POLICY_REQUIRED);
		}
		Program program = programRepository.save(request.toEntity(operatorUuid.toString()));
		eventRecorder.recordProgramUpserted(program);
		// 새 프로그램은 일정표·이미지가 없다. 이미지는 판매 시작 전에 붙인다
		return ProgramManagementResponse.from(program, List.of(), List.of());
	}

	@ProgramTransactional
	public ProgramManagementResponse updateProgram(UUID programUuid, UpdateProgramRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_UPDATE);
		validateTimetableFitsNights(program, request.nights());
		validateCategoryChange(program, request.category());
		program.updateInfo(request.toChange(), operatorUuid.toString());
		// 응답에 새 updatedAt 을 담으려고 변경을 바로 내보낸다
		programRepository.flush();
		eventRecorder.recordProgramUpserted(program);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	@ProgramTransactional
	public ProgramManagementResponse changeProgramStatus(UUID programUuid, ChangeProgramStatusRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_STATUS_UPDATE);
		validateNoOngoingBookingsBeforeStopping(program, request.status(), programUuid);
		if (request.status() == ProgramStatus.ACTIVE && program.getStatus() != ProgramStatus.ACTIVE) {
			validateReadyToSell(program);
		}
		Map<ProgramSchedule, ScheduleSale> before = saleTracker.captureProgram(program);
		program.changeStatus(request.status(), operatorUuid.toString());
		programRepository.flush();
		saleTracker.publishChanges(before);
		eventRecorder.recordProgramStatusChanged(program);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program),
			programReader.getImages(program));
	}

	// [임의] 회차가 남아 있으면 삭제를 막는다. 회차를 먼저 지워야 한다
	// 회차 삭제는 예약이 없을 때만 되므로, 결과적으로 예약이 남은 프로그램은 지울 수 없다 (12/02 결정과 일치)
	@ProgramTransactional
	// [12/6 수연 '일주일'정책 추가] 회차가 하나도 없어야 지울 수 있다 (결정 0015)
	// 오픈 전이거나, 예약 이력이 없고 오픈 후 1주일 이하면 행째 지운다. 아니면 판매 중지(SUSPENDED)로 남긴다
	public void deleteProgram(UUID programUuid, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_UPDATE);
		if (scheduleRepository.existsByProgram(program)) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_HAS_SCHEDULES);
		}
		if (canHardDelete(program, programUuid)) {
			program.markDeleted(operatorUuid.toString());
			programRepository.flush();
			eventRecorder.recordProgramStatusChanged(program);
			timetableRepository.deleteAllByProgramId(program.getId());
			imageCommandService.detachAll(program, operatorUuid);
			programRepository.delete(program);
			return;
		}
		program.changeStatus(ProgramStatus.SUSPENDED, operatorUuid.toString());
		programRepository.flush();
		eventRecorder.recordProgramStatusChanged(program);
	}

	// 예전 방식(deletedAt)으로 지운 회차 행이 남아 있으면 FK 때문에 행째 지울 수 없어 판매 중지로 남긴다
	private boolean canHardDelete(Program program, UUID programUuid) {
		if (!HardDeleteWindow.isOpen(program.getOpenedAt(), UtcDateTimes.now())) {
			return false;
		}
		if (program.getOpenedAt() != null && bookingClient.hasProgramBookingHistory(programUuid)) {
			return false;
		}
		return scheduleRepository.countAllRowsOfProgram(program.getId()) == 0;
	}

	// 프로그램이 속한 사찰 기준으로 권한을 확인한다
	private void checkPermission(Program program, UUID operatorUuid, OperatorAction action) {
		permissionChecker.check(operatorUuid, UUID.fromString(program.getTempleUuid()), action);
	}

	// PRG-P-009: 활성 회차가 있으면 종류를 바꿀 수 없다. 같은 종류를 다시 보내는 것은 변경이 아니다
	// 활성 회차 = 폐지(INACTIVE)가 아닌 회차(PRG-C-003 의 표현). [임의] 퇴실일이 지난 회차는 뺀다
	private void validateCategoryChange(Program program, ProgramCategory newCategory) {
		if (newCategory == null || newCategory == program.getCategory()) {
			return;
		}
		if (scheduleRepository.existsLiveNotEndedOfProgram(program, KstDateTimes.today())) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_CATEGORY_LOCKED);
		}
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

	// 등록 요청(임시 저장한 프로그램을 판매 가능한지 미리 검사, #71). 상태는 바꾸지 않는다
	// 판매 시작과 같은 검사를 쓴다. 조건이 늘면 validateReadyToSell 한 곳만 고친다
	@ProgramTransactional(readOnly = true)
	public void submitProgram(UUID programUuid, UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		checkPermission(program, operatorUuid, OperatorAction.PROGRAM_UPDATE);
		validateReadyToSell(program);
	}

	// 판매 가능 조건: 이미지 1장 이상 (PRG-I-002). 이름·종류·가격·이용 규칙은 등록 때 이미 필수다
	private void validateReadyToSell(Program program) {
		if (!mediaRepository.existsByProgram(program)) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_IMAGE_REQUIRED);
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
