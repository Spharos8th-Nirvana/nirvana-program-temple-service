package com.nirvana.programtemple.passport.event;

import com.fasterxml.jackson.databind.JsonNode;

// 팀 공통 이벤트 봉투 (AUTH-102). 이벤트별 값은 payload 안에만 있다
// occurredAt·producer·traceparent 는 passport 가 쓰지 않아 읽지 않는다
public record EventEnvelope(String eventId, String eventType, int schemaVersion, JsonNode payload) {
}
