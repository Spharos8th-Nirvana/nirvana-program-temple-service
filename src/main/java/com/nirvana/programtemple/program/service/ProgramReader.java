package com.nirvana.programtemple.program.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.client.TempleClient;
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
	private final TempleClient templeClient;

	public Program getProgram(UUID programUuid) {
		return programRepository.findByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	// 사용자에게 보이는 프로그램: 판매 중이고 사찰도 ACTIVE (#21, 12/07 결정)
	// 하나라도 아니면 있는지도 알리지 않으려고 PROGRAM_NOT_FOUND 로 답한다
	// 종료일이 지난 프로그램도 보여 준다. 회차가 없어 예약만 안 된다 (12/07 결정)
	public Program getOnSaleProgram(UUID programUuid) {
		Program program = programRepository.findOnSaleByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
		if (!templeClient.sellsPrograms(UUID.fromString(program.getTempleUuid()))) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND);
		}
		return program;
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
