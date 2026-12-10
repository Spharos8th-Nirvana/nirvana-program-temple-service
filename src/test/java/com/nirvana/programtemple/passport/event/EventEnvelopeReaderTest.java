package com.nirvana.programtemple.passport.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.fasterxml.jackson.databind.ObjectMapper;

class EventEnvelopeReaderTest {

	private final EventEnvelopeReader reader = new EventEnvelopeReader(new ObjectMapper());

	@Test
	void readEnvelope_readsRequiredFields() {
		EventEnvelope envelope = reader.readEnvelope(
			"{\"eventId\":\"e-1\",\"eventType\":\"BookingCompleted\",\"schemaVersion\":1,\"payload\":{\"a\":1}}");

		assertThat(envelope.eventId()).isEqualTo("e-1");
		assertThat(envelope.eventType()).isEqualTo("BookingCompleted");
		assertThat(envelope.schemaVersion()).isEqualTo(1);
		assertThat(envelope.payload().get("a").asInt()).isEqualTo(1);
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = {
		"",
		"not json",
		"[]",
		"{}",
		"{\"eventType\":\"X\",\"schemaVersion\":1,\"payload\":{}}",
		"{\"eventId\":\"e-1\",\"schemaVersion\":1,\"payload\":{}}",
		"{\"eventId\":\"e-1\",\"eventType\":\"X\",\"payload\":{}}",
		"{\"eventId\":\"e-1\",\"eventType\":\"X\",\"schemaVersion\":\"1\",\"payload\":{}}",
		"{\"eventId\":\"e-1\",\"eventType\":\"X\",\"schemaVersion\":1}",
		"{\"eventId\":\"e-1\",\"eventType\":\"X\",\"schemaVersion\":1,\"payload\":null}"
	})
	void readEnvelope_rejectsMalformedMessage(String message) {
		assertThatThrownBy(() -> reader.readEnvelope(message)).isInstanceOf(InvalidEventException.class);
	}

	@Test
	void validateSchemaVersion_rejectsUnknownVersion() {
		EventEnvelope envelope = reader.readEnvelope(
			"{\"eventId\":\"e-1\",\"eventType\":\"X\",\"schemaVersion\":2,\"payload\":{}}");

		assertThatThrownBy(() -> reader.validateSchemaVersion(envelope, 1))
			.isInstanceOf(InvalidEventException.class);
	}
}
