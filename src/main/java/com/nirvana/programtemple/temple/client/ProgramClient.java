package com.nirvana.programtemple.temple.client;

import java.util.UUID;

// 사찰 도메인이 프로그램 도메인에 묻는 것
// 지금은 같은 앱 안에서 바로 부르고(LocalProgramClient), 서비스를 나누면 HTTP 구현으로 바꾼다 (12/02 결정)
public interface ProgramClient {

	// 삭제되지 않은 프로그램이 하나라도 있는지
	boolean hasPrograms(UUID templeUuid);

	// 예약을 받을 수 있는(판매 중) 프로그램이 있는지
	boolean hasOnSalePrograms(UUID templeUuid);
}
