package com.nirvana.programtemple.temple.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.program.service.ProgramInternalService;

import lombok.RequiredArgsConstructor;

// 같은 앱 안의 프로그램 도메인을 바로 부르는 구현. 프로그램이 다른 서비스로 나가면 HTTP 구현으로 바꾼다
@Component
@RequiredArgsConstructor
public class LocalProgramClient implements ProgramClient {

	private final ProgramInternalService programInternalService;

	@Override
	public boolean hasPrograms(UUID templeUuid) {
		return programInternalService.hasPrograms(templeUuid);
	}

	@Override
	public boolean hasOnSalePrograms(UUID templeUuid) {
		return programInternalService.hasOnSalePrograms(templeUuid);
	}
}
