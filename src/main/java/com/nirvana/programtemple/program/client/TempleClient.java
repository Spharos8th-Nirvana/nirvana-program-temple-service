package com.nirvana.programtemple.program.client;

import java.util.UUID;

// 프로그램 도메인이 사찰 도메인에 묻는 것
// 지금은 같은 앱 안에서 바로 부르고(LocalTempleClient), 서비스를 나누면 HTTP 구현으로 바꾼다 (12/02 결정)
public interface TempleClient {

	// 사찰이 있고 프로그램을 등록할 수 있는 상태인지
	boolean canHostPrograms(UUID templeUuid);

	// 운영자의 내 사찰 UUID. 없으면 TEMPLE_NOT_FOUND
	UUID getMyTempleUuid(UUID operatorUuid);
}
