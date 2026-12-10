package com.nirvana.programtemple.passport.event;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

// Kafka 메시지(문자열)를 공통 봉투와 이벤트별 payload 로 바꾼다
// 형식이 잘못되면 InvalidEventException 을 던져 DLT 로 보낸다
@Component
@RequiredArgsConstructor
public class EventEnvelopeReader {

	private final ObjectMapper objectMapper;

	// 메시지를 봉투로 읽는다. 분기·중복 처리에 꼭 필요한 eventId·eventType·schemaVersion·payload 가 없으면 형식 오류
	public EventEnvelope readEnvelope(String message) {
		JsonNode root = parse(message);
		String eventId = text(root, "eventId");
		String eventType = text(root, "eventType");
		JsonNode schemaVersion = root.get("schemaVersion");
		JsonNode payload = root.get("payload");
		if (eventId == null || eventType == null || schemaVersion == null || !schemaVersion.isInt()
			|| payload == null || !payload.isObject()) {
			throw new InvalidEventException("Envelope is missing required fields");
		}
		return new EventEnvelope(eventId, eventType, schemaVersion.asInt(), payload);
	}

	// 아는 버전만 처리한다. 모르는 버전은 해석할 수 없으니 형식 오류(DLT)
	public void validateSchemaVersion(EventEnvelope envelope, int supportedVersion) {
		if (envelope.schemaVersion() != supportedVersion) {
			throw new InvalidEventException("Unknown schemaVersion " + envelope.schemaVersion());
		}
	}

	// 봉투의 payload 를 이벤트별 타입으로 바꾸고 필수 값을 확인한다
	public <T extends EventPayload> T readPayload(EventEnvelope envelope, Class<T> payloadType) {
		T payload;
		try {
			payload = objectMapper.treeToValue(envelope.payload(), payloadType);
		} catch (JsonProcessingException e) {
			throw new InvalidEventException("Payload is not " + payloadType.getSimpleName());
		}
		payload.validate();
		return payload;
	}

	private JsonNode parse(String message) {
		if (message == null) {
			throw new InvalidEventException("Message is empty");
		}
		try {
			JsonNode root = objectMapper.readTree(message);
			if (root == null || !root.isObject()) {
				throw new InvalidEventException("Message is not an event envelope");
			}
			return root;
		} catch (JsonProcessingException e) {
			throw new InvalidEventException("Message is not an event envelope");
		}
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return value != null && value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
	}
}
