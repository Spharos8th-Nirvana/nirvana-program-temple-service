package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 프로그램 한 건을 찾고, 없으면 PROGRAM_NOT_FOUND 를 던진다
@Component
@RequiredArgsConstructor
public class ProgramReader {

	private final ProgramRepository programRepository;

	public Program getProgram(UUID programUuid) {
		return programRepository.findByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	// [미구현] 사찰이 공개 상태인지도 봐야 한다. templeGates 사본이 생기면 조건에 더한다
	public Program getOnSaleProgram(UUID programUuid) {
		return programRepository.findOnSaleByUuid(programUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}
}
