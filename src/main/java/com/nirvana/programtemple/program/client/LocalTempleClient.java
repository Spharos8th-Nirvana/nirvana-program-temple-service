package com.nirvana.programtemple.program.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.temple.service.TempleInternalService;

import lombok.RequiredArgsConstructor;

// 같은 앱 안의 사찰 도메인을 바로 부르는 구현. 사찰이 다른 서비스로 나가면 HTTP 구현으로 바꾼다
@Component
@RequiredArgsConstructor
public class LocalTempleClient implements TempleClient {

	private final TempleInternalService templeInternalService;

	@Override
	public boolean canHostPrograms(UUID templeUuid) {
		return templeInternalService.canHostPrograms(templeUuid);
	}

	@Override
	public UUID getMyTempleUuid(UUID operatorUuid) {
		return templeInternalService.getMyTempleUuid(operatorUuid);
	}
}
