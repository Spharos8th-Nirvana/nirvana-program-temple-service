package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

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
import com.nirvana.programtemple.common.outbox.OutboxTopics;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

@ExtendWith(MockitoExtension.class)
class StampDesignEventRecorderTest {

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Mock
	private TempleOutboxEventRepository outboxRepository;

	private StampDesignEventRecorder recorder;

	@BeforeEach
	void setUp() {
		recorder = new StampDesignEventRecorder(new OutboxMessageFactory(objectMapper), outboxRepository);
	}

	@Test
	void recordActivated_savesTempleKeyedEventWithDesignFields() throws Exception {
		Temple temple = Temple.builder().name("청연사").createdBy(UUID.randomUUID().toString()).build();
		ReflectionTestUtils.setField(temple, "version", 7);
		StampDesign design = StampDesign.builder().templeId(1L).versionNo(3).mediaUuid(UUID.randomUUID().toString())
			.name("연꽃 도장").createdBy(UUID.randomUUID().toString()).build();

		recorder.recordActivated(temple, design);

		ArgumentCaptor<TempleOutboxEvent> captor = ArgumentCaptor.forClass(TempleOutboxEvent.class);
		verify(outboxRepository).save(captor.capture());
		TempleOutboxEvent event = captor.getValue();
		assertThat(event.getEventType()).isEqualTo("StampTemplateActivated");
		assertThat(event.getAggregateUuid()).isEqualTo(temple.getUuid());
		assertThat(OutboxTopics.keyOf(event.getEventType(), event.getAggregateType(), event.getAggregateUuid()))
			.isEqualTo(temple.getUuid());
		JsonNode payload = objectMapper.readTree(event.getPayload()).get("payload");
		assertThat(payload.get("templeUuid").asText()).isEqualTo(temple.getUuid());
		assertThat(payload.get("templateUuid").asText()).isEqualTo(design.getUuid());
		assertThat(payload.get("versionNo").asInt()).isEqualTo(3);
		assertThat(payload.get("name").asText()).isEqualTo("연꽃 도장");
		assertThat(payload.get("mediaUuid").asText()).isEqualTo(design.getMediaUuid());
		assertThat(payload.get("sourceVersion").asLong()).isEqualTo(7L);
	}
}
