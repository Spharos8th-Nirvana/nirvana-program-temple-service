package com.nirvana.programtemple.passport.event;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.event.EventEnvelope;
import com.nirvana.programtemple.common.event.EventEnvelopeReader;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.passport.service.StampIssueCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 이용완료 이벤트로 스탬프를 발급한다 (18번, 통합본 D-2)
// 같은 토픽에 예약 생성·취소 이벤트(13·15~17번)도 오므로 BookingCompleted 외에는 무시하고 커밋한다
// 토픽·그룹 이름은 코드에 고정한다 (K-08). 레코드 키는 bookingUuid 다 (K-09)
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingCompletedConsumer {

	static final String TOPIC = "nirvana.booking.booking-lifecycle";
	static final String GROUP_ID = "passport-booking-completion";
	private static final int SCHEMA_VERSION = 1;

	private final EventEnvelopeReader envelopeReader;
	private final StampIssueCommandService stampIssueCommandService;

	@KafkaListener(topics = TOPIC, groupId = GROUP_ID)
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!BookingCompletedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		envelopeReader.validateSchemaVersion(envelope, SCHEMA_VERSION);
		BookingCompletedPayload payload = envelopeReader.readPayload(envelope, BookingCompletedPayload.class);
		// 키와 payload 의 대상이 다르면 보낸 쪽 실수다
		if (!payload.bookingUuid().equals(record.key())) {
			throw new InvalidEventException("Record key does not match bookingUuid");
		}
		stampIssueCommandService.issue(envelope.eventId(), envelope.eventType(), payload);
	}
}
