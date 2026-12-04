package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.repository.ProgramRepository;

import lombok.RequiredArgsConstructor;

// 다른 도메인(사찰 등)에 프로그램 정보를 알려 주는 창구. 엔티티가 아니라 값만 돌려준다
// 서비스를 나누면 이 메서드들이 내부 HTTP API 가 된다
@Service
@RequiredArgsConstructor
@ProgramTransactional(readOnly = true)
public class ProgramInternalService {

	private final ProgramRepository programRepository;

	public boolean hasPrograms(UUID templeUuid) {
		return programRepository.existsByTempleUuid(templeUuid.toString());
	}

	public boolean hasOnSalePrograms(UUID templeUuid) {
		return programRepository.existsOnSaleByTempleUuid(templeUuid.toString());
	}
}
