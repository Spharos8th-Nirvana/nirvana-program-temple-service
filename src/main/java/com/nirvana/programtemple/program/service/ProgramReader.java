package com.nirvana.programtemple.program.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramTimetableRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 한 건을 찾고, 없으면 PROGRAM_NOT_FOUND 를 던진다. 상세 응답에 붙일 일정표도 읽는다
@Component
@RequiredArgsConstructor
public class ProgramReader {

	private final ProgramRepository programRepository;
	private final ProgramTimetableRepository timetableRepository;

	public Program getProgram(UUID programUuid) {
		return programRepository.findByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	// [미구현] 사찰이 공개 상태인지도 봐야 한다. templeGates 사본이 생기면 조건에 더한다
	public Program getOnSaleProgram(UUID programUuid) {
		return programRepository.findOnSaleByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	// 프로그램 공통 일정표. 일차 → 시작 시각 순
	public List<ProgramTimetableResponse> getTimetables(Program program) {
		return ProgramTimetableResponse.listOf(
			timetableRepository.findByProgramAndScheduleIsNullOrderByDayNoAscStartTimeAsc(program));
	}

	// 이 사찰의 프로그램만 찾는다. 다른 사찰 프로그램은 있는지도 알리지 않으려고 PROGRAM_NOT_FOUND 로 답한다
	public Program getProgramOfTemple(UUID programUuid, UUID templeUuid) {
		Program program = getProgram(programUuid);
		if (!program.getTempleUuid().equalsIgnoreCase(templeUuid.toString())) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND);
		}
		return program;
	}
}
