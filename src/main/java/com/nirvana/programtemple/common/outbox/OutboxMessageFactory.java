package com.nirvana.programtemple.common.outbox;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

// 이벤트 메시지를 만든다 (#55)
// [임의] 공통 형식: 최상위에 eventId·eventType·schemaVersion·occurredAt 을 두고 이벤트 필드를 나란히 둔다
// Member 소비자(member#56)가 TempleUpserted 의 eventType·eventId·templeUuid 를 최상위에서 읽어 이 모양으로 맞췄다
// 팀 공통 형식이 정해지면 여기만 바꾼다
@Component
@RequiredArgsConstructor
public class OutboxMessageFactory {

	public static final int SCHEMA_VERSION = 1;

	private final ObjectMapper objectMapper;

	// fields 는 이벤트별 필드. 순서를 지키려면 LinkedHashMap 을 넘긴다
	public OutboxMessage create(String aggregateType, String aggregateUuid, String eventType,
		Map<String, Object> fields) {
		String eventId = UUID.randomUUID().toString();
		Map<String, Object> message = new LinkedHashMap<>();
		message.put("eventId", eventId);
		message.put("eventType", eventType);
		message.put("schemaVersion", SCHEMA_VERSION);
		message.put("occurredAt", Instant.now().toString());
		message.putAll(fields);
		return new OutboxMessage(eventId, aggregateType, aggregateUuid, eventType, toJson(message));
	}

	// 이벤트 필드 목록. 키·값을 번갈아 넘긴다. 값이 null 이어도 된다 (Map.of 는 null 을 못 받는다)
	public static Map<String, Object> fields(Object... keyValues) {
		if (keyValues.length % 2 != 0) {
			throw new IllegalArgumentException("keyValues must be key-value pairs");
		}
		Map<String, Object> fields = new LinkedHashMap<>();
		for (int i = 0; i < keyValues.length; i += 2) {
			fields.put((String)keyValues[i], keyValues[i + 1]);
		}
		return fields;
	}

	private String toJson(Map<String, Object> message) {
		try {
			return objectMapper.writeValueAsString(message);
		} catch (JsonProcessingException e) {
			// 필드가 문자열·숫자·날짜뿐이라 일어나지 않는다. 일어나면 업무 변경도 같이 되돌린다
			throw new IllegalStateException("Failed to serialize outbox message", e);
		}
	}
}
