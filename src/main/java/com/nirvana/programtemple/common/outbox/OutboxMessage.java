package com.nirvana.programtemple.common.outbox;

// outbox 한 행에 들어갈 내용. payloadJson 은 OutboxMessageFactory 가 만든다
public record OutboxMessage(
	String eventId,
	String aggregateType,
	String aggregateUuid,
	String eventType,
	String payloadJson
) {
}
