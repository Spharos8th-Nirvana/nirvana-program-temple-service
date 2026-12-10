package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.StatusChangerType;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

@ExtendWith(MockitoExtension.class)
class TempleEventRecorderTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Mock
	private TempleOutboxEventRepository outboxRepository;

	@Mock
	private TempleImageReader imageReader;

	private TempleEventRecorder recorder;

	@BeforeEach
	void setUp() {
		recorder = new TempleEventRecorder(new OutboxMessageFactory(objectMapper), outboxRepository, imageReader);
	}

	// 예약이 필수로 읽는 값이다. null 이면 형식 오류로 DLT 로 간다 (통합본 7번)
	@Test
	void recordUpserted_fillsFieldsRequiredByBooking() throws Exception {
		Temple temple = temple(TempleStatus.PREPARING, 4);

		recorder.recordUpserted(temple);

		JsonNode payload = savedPayloads(1).get(0);
		assertThat(payload.get("name").asText()).isEqualTo("테스트 사찰");
		assertThat(payload.get("status").asText()).isEqualTo("PREPARING");
		assertThat(payload.get("statusChanging").isBoolean()).isTrue();
		assertThat(payload.get("sourceVersion").asLong()).isEqualTo(4);
		assertThat(payload.has("maxConcurrentCapacity")).isTrue();
	}

	@Test
	void recordStatusChanged_followsIntegratedFields() throws Exception {
		Temple temple = temple(TempleStatus.ACTIVE, 5);

		recorder.recordStatusChanged(temple, TempleStatus.PREPARING, StatusChangerType.OWNER, "운영 시작");

		JsonNode payload = savedPayloads(1).get(0);
		assertThat(payload.get("beforeStatus").asText()).isEqualTo("PREPARING");
		assertThat(payload.get("status").asText()).isEqualTo("ACTIVE");
		assertThat(payload.get("changedByType").asText()).isEqualTo("OWNER");
		assertThat(payload.get("reason").asText()).isEqualTo("운영 시작");
		assertThat(payload.get("sourceVersion").asLong()).isEqualTo(5);
		assertThat(payload.has("previousStatus")).isFalse();
	}

	@Test
	void recordStatusChanged_byAdmin_writesAdminChangedByType() throws Exception {
		recorder.recordStatusChanged(temple(TempleStatus.INACTIVE, 6), TempleStatus.ACTIVE, StatusChangerType.ADMIN,
			"운영 정책 위반");

		JsonNode payload = savedPayloads(1).get(0);
		assertThat(payload.get("changedByType").asText()).isEqualTo("ADMIN");
		assertThat(payload.get("reason").asText()).isEqualTo("운영 정책 위반");
	}

	@Test
	void recordStatusChanged_withoutReason_keepsReasonNull() throws Exception {
		recorder.recordStatusChanged(temple(TempleStatus.ACTIVE, 5), TempleStatus.PREPARING, StatusChangerType.OWNER, null);

		assertThat(savedPayloads(1).get(0).get("reason").isNull()).isTrue();
	}

	// 7번과 19번은 같은 트랜잭션에서 같은 sourceVersion 을 쓴다
	@Test
	void upsertedAndStatusChanged_shareSourceVersion() throws Exception {
		Temple temple = temple(TempleStatus.ACTIVE, 9);

		recorder.recordUpserted(temple);
		recorder.recordStatusChanged(temple, TempleStatus.PREPARING, StatusChangerType.OWNER, null);

		List<JsonNode> payloads = savedPayloads(2);
		assertThat(payloads.get(0).get("sourceVersion").asLong())
			.isEqualTo(payloads.get(1).get("sourceVersion").asLong());
	}

	private List<JsonNode> savedPayloads(int expectedCount) throws Exception {
		ArgumentCaptor<TempleOutboxEvent> captor = ArgumentCaptor.forClass(TempleOutboxEvent.class);
		verify(outboxRepository, times(expectedCount)).save(captor.capture());
		return captor.getAllValues().stream().map(event -> {
			try {
				return objectMapper.readTree(event.getPayload()).get("payload");
			} catch (Exception e) {
				throw new IllegalStateException(e);
			}
		}).toList();
	}

	private Temple temple(TempleStatus status, int version) {
		Temple temple = Temple.builder()
			.name("테스트 사찰")
			.region("11")
			.postalCode("00000")
			.address("테스트 주소")
			.contactNumber("000-0000-0000")
			.createdBy(UUID.randomUUID().toString())
			.build();
		ReflectionTestUtils.setField(temple, "status", status);
		ReflectionTestUtils.setField(temple, "version", version);
		lenient().when(imageReader.thumbnailUrlOf(temple)).thenReturn(null);
		return temple;
	}
}
