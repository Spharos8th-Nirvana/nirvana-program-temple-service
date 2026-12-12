package com.nirvana.programtemple.passport.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nirvana.programtemple.common.event.EventEnvelopeReader;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.passport.service.StampTemplateReferenceCommandService;

@ExtendWith(MockitoExtension.class)
class StampTemplateActivatedConsumerTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final String TEMPLATE_UUID = UUID.randomUUID().toString();
	private static final String MEDIA_UUID = UUID.randomUUID().toString();

	@Mock
	private StampTemplateReferenceCommandService referenceCommandService;

	private StampTemplateActivatedConsumer consumer;

	@BeforeEach
	void setUp() {
		consumer = new StampTemplateActivatedConsumer(new EventEnvelopeReader(new ObjectMapper()),
			referenceCommandService);
	}

	@Test
	void receive_appliesTemplateCopy() {
		consumer.receive(record(TEMPLE_UUID, message("StampTemplateActivated", 1, payload("연꽃 도장", 7))));

		ArgumentCaptor<StampTemplateActivatedPayload> captor =
			ArgumentCaptor.forClass(StampTemplateActivatedPayload.class);
		then(referenceCommandService).should().apply(eq("e-1"), eq("StampTemplateActivated"), captor.capture());
		assertThat(captor.getValue().templateUuid()).isEqualTo(TEMPLATE_UUID);
		assertThat(captor.getValue().name()).isEqualTo("연꽃 도장");
		assertThat(captor.getValue().sourceVersion()).isEqualTo(7L);
	}

	@Test
	void receive_ignoresOtherEventTypes() {
		consumer.receive(record(TEMPLE_UUID, message("TempleUpserted", 1, "{}")));

		then(referenceCommandService).should(never()).apply(any(), any(), any());
	}

	@Test
	void receive_rejectsPayloadWithoutName() {
		String payload = "{\"templeUuid\":\"%s\",\"templateUuid\":\"%s\",\"mediaUuid\":\"%s\",\"sourceVersion\":7}"
			.formatted(TEMPLE_UUID, TEMPLATE_UUID, MEDIA_UUID);

		assertThatThrownBy(() -> consumer.receive(record(TEMPLE_UUID,
			message("StampTemplateActivated", 1, payload)))).isInstanceOf(InvalidEventException.class);
	}

	@Test
	void receive_rejectsKeyThatDiffersFromTempleUuid() {
		assertThatThrownBy(() -> consumer.receive(record(UUID.randomUUID().toString(),
			message("StampTemplateActivated", 1, payload("연꽃 도장", 7))))).isInstanceOf(InvalidEventException.class);
	}

	private static String payload(String name, long sourceVersion) {
		return ("{\"templeUuid\":\"%s\",\"templateUuid\":\"%s\",\"versionNo\":1,\"name\":\"%s\","
			+ "\"mediaUuid\":\"%s\",\"sourceVersion\":%d}").formatted(TEMPLE_UUID, TEMPLATE_UUID, name, MEDIA_UUID,
			sourceVersion);
	}

	private static String message(String eventType, int schemaVersion, String payload) {
		return "{\"eventId\":\"e-1\",\"eventType\":\"%s\",\"schemaVersion\":%d,\"payload\":%s}".formatted(eventType,
			schemaVersion, payload);
	}

	private static ConsumerRecord<String, String> record(String key, String value) {
		return new ConsumerRecord<>("nirvana.temple.stamp-template-activated", 0, 0L, key, value);
	}
}
