package com.nirvana.programtemple.program.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramTimetable;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 공통 일정표 통째 교체 (#40, 설계안 5장)
// [권한] 일정표 교체는 프로그램 수정으로 보고 programUpdate 를 확인한다. MANAGER 이상 가능 (PRG-A-003)
@Service
@RequiredArgsConstructor
public class ProgramTimetableCommandService {

	// [임의] 프로그램당 최대 줄 수 (설계안 5장 3번)
	static final int MAX_ROWS = 30;

	private final ProgramTimetableRepository timetableRepository;
	private final ProgramReader programReader;
	private final OperatorPermissionChecker permissionChecker;

	// 새 행을 모두 검증한 뒤 공통 행을 지우고 넣는다. 한 트랜잭션이라 중간에 실패하면 이전 일정표가 남는다
	@ProgramTransactional
	public List<ProgramTimetableResponse> replaceTimetables(UUID programUuid, ReplaceProgramTimetablesRequest request,
		UUID operatorUuid) {
		Program program = programReader.getProgram(programUuid);
		permissionChecker.check(operatorUuid, UUID.fromString(program.getTempleUuid()), OperatorAction.PROGRAM_UPDATE);
		if (request.items().size() > MAX_ROWS) {
			throw new BusinessException(ProgramErrorCode.INVALID_TIMETABLE);
		}
		List<ProgramTimetable> timetables = request.items().stream()
			.map(item -> item.toEntity(program, operatorUuid.toString()))
			.toList();
		timetableRepository.deleteCommonByProgramId(program.getId());
		return ProgramTimetableResponse.listOf(timetableRepository.saveAll(timetables));
	}
}
