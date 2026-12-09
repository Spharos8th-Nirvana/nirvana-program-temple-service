package com.nirvana.programtemple.temple.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

import lombok.RequiredArgsConstructor;

// 취소·환불 정책 새 버전 이벤트를 outboxEvents 에 저장한다 (#72). 정책을 바꾸는 트랜잭션 안에서 불러야 한다
// [임의] 통합본 27번(환불 정책 변경)은 이름·payload 가 정해지지 않아 CancellationPolicyActivated 로 둔다
// 발행은 #23. 다른 서비스가 사본을 만들 수 있게 구간 전체를 담는다
@Component
@RequiredArgsConstructor
public class CancellationPolicyEventRecorder {

	static final String AGGREGATE_TYPE = "CANCELLATION_POLICY";

	private final OutboxMessageFactory messageFactory;
	private final TempleOutboxEventRepository outboxRepository;

	public void recordActivated(Temple temple, CancellationPolicySet set, List<CancellationPolicyRule> rules) {
		List<Map<String, Object>> ruleFields = rules.stream()
			.map(rule -> Map.<String, Object>of(
				"deadlineDaysBefore", rule.getDeadlineDaysBefore(),
				"refundRate", rule.getRefundRate()))
			.toList();
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			AGGREGATE_TYPE, set.getUuid(), "CancellationPolicyActivated", fields(
				"templeUuid", temple.getUuid(),
				"policySetUuid", set.getUuid(),
				"versionNo", set.getVersionNo(),
				"rules", ruleFields))));
	}
}
