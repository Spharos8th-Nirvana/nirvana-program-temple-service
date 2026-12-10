package com.nirvana.programtemple.common.outbox;

// outboxEvents.status. 발행기가 브로커 수신을 확인한 뒤에만 PUBLISHED 로 바꾼다. 포기한 행은 FAILED
public enum OutboxStatus {
	PENDING,
	PUBLISHED,
	FAILED
}
