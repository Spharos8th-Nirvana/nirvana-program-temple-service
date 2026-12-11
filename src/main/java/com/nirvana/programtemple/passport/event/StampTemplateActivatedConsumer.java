package com.nirvana.programtemple.passport.event;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.event.EventEnvelope;
import com.nirvana.programtemple.common.event.EventEnvelopeReader;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.passport.service.StampTemplateReferenceCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 사찰의 도안 활성화 이벤트로 도안 사본을 만든다. 발행은 temple 의 StampDesignEventRecorder
// [임의] 통합본에 없는 이벤트라 토픽·그룹 이름을 정했다. 레코드 키는 templeUuid 다
@Slf4j
@Component
@RequiredArgsConstructor
public class StampTemplateActivatedConsumer {

	static final String TOPIC = "nirvana.temple.stamp-template-activated";
	static final String GROUP_ID = "passport-stamp-template";
	private static final int SCHEMA_VERSION = 1;

	private final EventEnvelopeReader envelopeReader;
	private final StampTemplateReferenceCommandService referenceCommandService;

	@KafkaListener(topics = TOPIC, groupId = GROUP_ID)
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!StampTemplateActivatedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		envelopeReader.validateSchemaVersion(envelope, SCHEMA_VERSION);
		StampTemplateActivatedPayload payload =
			envelopeReader.readPayload(envelope, StampTemplateActivatedPayload.class);
		if (!payload.templeUuid().equals(record.key())) {
			throw new InvalidEventException("Record key does not match templeUuid");
		}
		referenceCommandService.apply(envelope.eventId(), envelope.eventType(), payload);
	}
}
