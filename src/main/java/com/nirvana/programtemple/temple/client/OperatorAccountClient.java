package com.nirvana.programtemple.temple.client;

import java.util.UUID;

// 사찰 도메인이 auth 서비스에 알리는 것
public interface OperatorAccountClient {

	// 사업자 승인이 끝난 운영자 계정을 승인 대기(PENDING_APPROVAL)에서 사용 가능 상태로 바꾼다
	void activateApprovedOperator(UUID operatorUuid);
}
