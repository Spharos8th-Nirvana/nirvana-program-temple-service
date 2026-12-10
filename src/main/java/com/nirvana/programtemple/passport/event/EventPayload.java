package com.nirvana.programtemple.passport.event;

import java.util.UUID;

// 이벤트별 payload 가 지켜야 하는 것. 필수 값이 없거나 UUID 형식이 아니면 InvalidEventException
public interface EventPayload {

	void validate();

	// payload 가 UUID 로 쓰는 값을 확인한다. 이름만 알리고 값은 로그에 남기지 않는다
	static void requireUuid(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new InvalidEventException("Payload is missing " + field);
		}
		try {
			UUID.fromString(value);
		} catch (IllegalArgumentException e) {
			throw new InvalidEventException("Payload " + field + " is not a UUID");
		}
	}

	static void requireText(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new InvalidEventException("Payload is missing " + field);
		}
	}
}
