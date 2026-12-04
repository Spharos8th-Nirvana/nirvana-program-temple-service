package com.nirvana.programtemple.temple.client;

import java.util.UUID;

import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

// [논의 필요] 승인 결과를 auth 에 API 호출로 알릴지, 이벤트(Kafka)로 알릴지 (채연님)
// [미구현] 정해지기 전까지는 로그만 남긴다. 승인해도 운영자 계정 상태는 auth 에서 바뀌지 않는다
@Slf4j
@Component
public class StubOperatorAccountClient implements OperatorAccountClient {

	@Override
	public void activateApprovedOperator(UUID operatorUuid) {
		log.warn("Auth API not connected. Operator {} was approved but account status was not changed", operatorUuid);
	}
}
