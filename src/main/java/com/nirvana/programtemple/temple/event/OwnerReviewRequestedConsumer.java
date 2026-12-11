package com.nirvana.programtemple.temple.event;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.event.EventEnvelope;
import com.nirvana.programtemple.common.event.EventEnvelopeReader;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// Auth 의 운영자 가입 사업자 심사 접수 요청을 받아 심사 대상으로 접수한다
// 토픽·그룹 이름은 코드에 고정한다 (K-08). 레코드 키는 applicationUuid 다
// 접수 규칙에 어긋난 신청(이미 승인된 운영자 등)은 다시 받아도 결과가 같아 재시도 없이 DLT 로 보낸다
// [미구현] 접수 실패 알림(OwnerReviewSubmissionFailed)은 이번 범위가 아니다
@Slf4j
@Component
@RequiredArgsConstructor
public class OwnerReviewRequestedConsumer {

	static final String TOPIC = "nirvana.auth.owner-review-requested";
	static final String GROUP_ID = "temple-owner-review";
	private static final int SCHEMA_VERSION = 1;

	private final EventEnvelopeReader envelopeReader;
	private final BusinessApprovalCommandService commandService;

	@KafkaListener(topics = TOPIC, groupId = GROUP_ID)
	public void receive(ConsumerRecord<String, String> record) {
		EventEnvelope envelope = envelopeReader.readEnvelope(record.value());
		if (!OwnerReviewRequestedPayload.EVENT_TYPE.equals(envelope.eventType())) {
			log.debug("Unhandled event type ignored. eventType={}", envelope.eventType());
			return;
		}
		envelopeReader.validateSchemaVersion(envelope, SCHEMA_VERSION);
		OwnerReviewRequestedPayload payload = envelopeReader.readPayload(envelope, OwnerReviewRequestedPayload.class);
		if (!payload.applicationUuid().equals(record.key())) {
			throw new InvalidEventException("Record key does not match applicationUuid");
		}
		try {
			commandService.receive(payload);
		} catch (BusinessException e) {
			throw new InvalidEventException("Review request rejected: " + e.getErrorCode());
		}
	}
}
