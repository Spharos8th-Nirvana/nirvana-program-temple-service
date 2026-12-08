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

	// 소비자(Member #56)가 최상위에서 eventId·eventType 과 이벤트 필드를 읽는다
	@Test
	void putsCommonAndEventFieldsAtTopLevel() throws Exception {
		OutboxMessage message = factory.create("TEMPLE", "temple-uuid", "TempleUpserted",
			fields("templeUuid", "temple-uuid", "ownerOperatorUuid", "owner-uuid", "addressDetail", null,
				"startDate", LocalDate.of(2027, 1, 10)));

		JsonNode json = objectMapper.readTree(message.payloadJson());
		assertThat(json.get("eventId").asText()).isEqualTo(message.eventId());
		assertThat(json.get("eventType").asText()).isEqualTo("TempleUpserted");
		assertThat(json.get("schemaVersion").asInt()).isEqualTo(OutboxMessageFactory.SCHEMA_VERSION);
		assertThat(json.hasNonNull("occurredAt")).isTrue();
		assertThat(json.get("ownerOperatorUuid").asText()).isEqualTo("owner-uuid");
		assertThat(json.get("addressDetail").isNull()).isTrue();
		assertThat(json.get("startDate").asText()).isEqualTo("2027-01-10");
		assertThat(message.aggregateType()).isEqualTo("TEMPLE");
		assertThat(message.aggregateUuid()).isEqualTo("temple-uuid");
	}
}
