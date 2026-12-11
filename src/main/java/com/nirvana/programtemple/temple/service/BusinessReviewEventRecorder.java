package com.nirvana.programtemple.temple.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

import lombok.RequiredArgsConstructor;

// 사업자 심사 결과 이벤트(BusinessApproved 5번, BusinessRejected 6번)를 outboxEvents 에 저장한다 (#96)
// Auth 가 operatorUuid 로 받으므로 aggregateType 은 OPERATOR, aggregateUuid 는 운영자 UUID 다 (Kafka 키)
// 토픽 nirvana.temple.business-review-decided 는 발행기(OutboxTopics)가 이벤트 이름으로 정한다
// 심사 결과를 바꾸는 트랜잭션 안에서, 처리 시각(reviewedAt)이 정해진 뒤에 불러야 한다
@Component
@RequiredArgsConstructor
public class BusinessReviewEventRecorder {

	static final String AGGREGATE_TYPE = "OPERATOR";
	static final String SUBMITTED_AGGREGATE_TYPE = "OWNER_APPLICATION";

	private final OutboxMessageFactory messageFactory;
	private final TempleOutboxEventRepository outboxRepository;

	public void recordApproved(BusinessApprovalRequest request) {
		record(request, "BusinessApproved", null);
	}

	public void recordRejected(BusinessApprovalRequest request) {
		record(request, "BusinessRejected", request.getRejectReason());
	}

	// 심사 접수 결과(OwnerReviewSubmitted). Auth 가 applicationUuid 로 받으므로 Kafka 키는 가입 신청 번호다
	public void recordSubmitted(BusinessApprovalRequest request) {
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			SUBMITTED_AGGREGATE_TYPE, request.getApplicationUuid(), "OwnerReviewSubmitted", fields(
				"applicationUuid", request.getApplicationUuid(),
				"operatorUuid", request.getOperatorUuid(),
				"approvalUuid", request.getUuid()))));
	}

	// 심사 접수 실패(OwnerReviewSubmissionFailed). 접수 규칙에 어긋난 신청을 Auth 에 알린다. 키는 가입 신청 번호다
	// 신청 행을 저장하지 않으므로 값은 받은 이벤트에서 가져온다. reasonCode 는 대문자·숫자·밑줄이다 (Auth 검사 형식)
	public void recordSubmissionFailed(String applicationUuid, String operatorUuid, String reasonCode) {
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			SUBMITTED_AGGREGATE_TYPE, applicationUuid, "OwnerReviewSubmissionFailed", fields(
				"applicationUuid", applicationUuid,
				"operatorUuid", operatorUuid,
				"reasonCode", reasonCode))));
	}

	// 승인이면 rejectReason 은 null 이다
	private void record(BusinessApprovalRequest request, String eventType, String rejectReason) {
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			AGGREGATE_TYPE, request.getOperatorUuid(), eventType, fields(
				"operatorUuid", request.getOperatorUuid(),
				"approvalRequestUuid", request.getUuid(),
				"decidedAt", UtcDateTimes.toInstant(request.getReviewedAt()).toString(),
				"rejectReason", rejectReason))));
	}
}
