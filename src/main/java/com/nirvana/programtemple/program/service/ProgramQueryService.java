package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.AdminProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.MyProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.ProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramDetailResponse;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 조회. 일반 사용자는 판매 중인 것만, 관리자는 모두 본다
@Service
@RequiredArgsConstructor
@ProgramTransactional(readOnly = true)
public class ProgramQueryService {

	// [임의] 목록은 최근 등록 순
	private static final Sort LIST_SORT = Sort.by(Sort.Direction.DESC, "id");

	private final ProgramRepository programRepository;
	private final ProgramReader programReader;
	private final MyTempleResolver myTempleResolver;

	public ProgramDetailResponse getOnSaleProgram(UUID programUuid) {
		Program program = programReader.getOnSaleProgram(programUuid);
		return ProgramDetailResponse.from(program, programReader.getTimetables(program));
	}

	public PageResponse<ProgramSummaryResponse> listOnSalePrograms(ProgramSearchRequest condition,
		PageQuery pageQuery) {
		return PageResponse.of(
			programRepository.searchOnSalePrograms(condition.templeUuidText(), condition.category(),
				pageQuery.toPageable(LIST_SORT)),
			ProgramSummaryResponse::from);
	}

	public ProgramManagementResponse getProgram(UUID programUuid) {
		Program program = programReader.getProgram(programUuid);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}

	public PageResponse<ProgramSummaryResponse> listPrograms(AdminProgramSearchRequest condition,
		PageQuery pageQuery) {
		return PageResponse.of(
			programRepository.searchPrograms(condition.templeUuidText(), condition.statuses(),
				pageQuery.toPageable(LIST_SORT)),
			ProgramSummaryResponse::from);
	}

	// 운영자: 내 사찰 프로그램 목록. 판매 상태와 상관없이 본다 (#42)
	public PageResponse<ProgramSummaryResponse> listMyPrograms(UUID operatorUuid, MyProgramSearchRequest condition,
		PageQuery pageQuery) {
		UUID templeUuid = myTempleResolver.resolve(operatorUuid, OperatorAction.PROGRAM_READ);
		return PageResponse.of(
			programRepository.searchPrograms(templeUuid.toString(), condition.statuses(),
				pageQuery.toPageable(LIST_SORT)),
			ProgramSummaryResponse::from);
	}

	// 운영자: 내 사찰 프로그램 관리 상세 (일정표 포함)
	public ProgramManagementResponse getMyProgram(UUID operatorUuid, UUID programUuid) {
		UUID templeUuid = myTempleResolver.resolve(operatorUuid, OperatorAction.PROGRAM_READ);
		Program program = programReader.getProgramOfTemple(programUuid, templeUuid);
		return ProgramManagementResponse.from(program, programReader.getTimetables(program));
	}
}
