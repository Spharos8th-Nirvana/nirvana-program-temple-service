package com.nirvana.programtemple.common.outbox;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

class OutboxMessageFactoryTest {

	// Spring Boot 기본 ObjectMapper 처럼 날짜를 문자열로 쓴다
	private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules()
		.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

	private final OutboxMessageFactory factory = new OutboxMessageFactory(objectMapper);

	// 팀 공통 형식(AUTH-102): 공통 필드는 최상위, 이벤트 필드는 payload 안
	@Test
	void wrapsEventFieldsInTeamEnvelope() throws Exception {
		OutboxMessage message = factory.create("TEMPLE", "temple-uuid", "TempleUpserted",
			fields("templeUuid", "temple-uuid", "ownerOperatorUuid", "owner-uuid", "addressDetail", null,
				"startDate", LocalDate.of(2027, 1, 10)));

		JsonNode json = objectMapper.readTree(message.payloadJson());
		assertThat(json.get("eventId").asText()).isEqualTo(message.eventId());
		assertThat(json.get("eventType").asText()).isEqualTo("TempleUpserted");
		assertThat(json.get("schemaVersion").asInt()).isEqualTo(OutboxMessageFactory.SCHEMA_VERSION);
		assertThat(json.hasNonNull("occurredAt")).isTrue();
		assertThat(json.get("producer").asText()).isEqualTo(OutboxMessageFactory.PRODUCER);
		assertThat(json.get("traceparent").isNull()).isTrue();
		assertThat(json.has("ownerOperatorUuid")).isFalse();
		JsonNode payload = json.get("payload");
		assertThat(payload.get("ownerOperatorUuid").asText()).isEqualTo("owner-uuid");
		assertThat(payload.get("addressDetail").isNull()).isTrue();
		assertThat(payload.get("startDate").asText()).isEqualTo("2027-01-10");
		assertThat(message.aggregateType()).isEqualTo("TEMPLE");
		assertThat(message.aggregateUuid()).isEqualTo("temple-uuid");
	}
}
