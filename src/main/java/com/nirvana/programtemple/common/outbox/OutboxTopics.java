package com.nirvana.programtemple.common.outbox;

import java.util.List;
import java.util.Map;

// outbox 이벤트가 나갈 Kafka 토픽과 레코드 키
// 토픽은 통합본 D-1 의 이벤트별 안(nirvana.<도메인>.<이벤트>)을 기본으로 한다. 합의가 대상별 안으로 바뀌면 이 표만 고친다 (K-08)
public final class OutboxTopics {

	private static final String MEDIA_TOPIC = "nirvana.media.media-lifecycle";
	private static final String SCHEDULE_TOPIC = "nirvana.program.schedule-lifecycle";

	private static final Map<String, String> TOPICS = Map.ofEntries(
		// 회차 (22~24번) 예약이 재고 사본에 쓴다
		Map.entry("ScheduleCreated", SCHEDULE_TOPIC),
		Map.entry("ScheduleUpdated", SCHEDULE_TOPIC),
		Map.entry("ScheduleCapacityChanged", SCHEDULE_TOPIC),
		Map.entry("ScheduleSaleStatusChanged", SCHEDULE_TOPIC),
		// [임의] 화면용 이벤트(#55)는 통합본에 토픽이 없어 이벤트 이름으로 정한다
		Map.entry("ScheduleUpserted", "nirvana.program.schedule-upserted"),
		Map.entry("ProgramUpserted", "nirvana.program.program-upserted"),
		Map.entry("ProgramStatusChanged", "nirvana.program.program-status-changed"),
		Map.entry("ProgramAdminSuspended", "nirvana.program.program-admin-suspended"),
		Map.entry("TempleUpserted", "nirvana.temple.temple-upserted"),
		Map.entry("TempleStatusChanged", "nirvana.temple.temple-status-changed"),
		Map.entry("BusinessApproved", "nirvana.temple.business-review-decided"),
		Map.entry("BusinessRejected", "nirvana.temple.business-review-decided"),
		// 운영자 가입 심사 접수 결과. Auth 가 applicationUuid 키로 받는다
		Map.entry("OwnerReviewSubmitted", "nirvana.temple.owner-review-submission-result"),
		Map.entry("OwnerReviewSubmissionFailed", "nirvana.temple.owner-review-submission-result"),
		// [임의] 27번 환불 규정 변경은 통합본에 토픽이 아직 없다
		Map.entry("CancellationPolicyActivated", "nirvana.temple.cancellation-policy-activated"),
		// [임의] 스탬프 도안 활성화는 통합본에 없다. passport 가 도안 사본을 만든다 (#27)
		Map.entry("StampTemplateActivated", "nirvana.temple.stamp-template-activated"),
		Map.entry("MediaAttached", MEDIA_TOPIC),
		Map.entry("MediaDetached", MEDIA_TOPIC));

	private OutboxTopics() {
	}

	// 발행하는 토픽 이름 (중복 없이, 정렬)
	public static List<String> allTopics() {
		return TOPICS.values().stream().distinct().sorted().toList();
	}

	// 모르는 이벤트 이름은 예외로 알려 실패 횟수에 남긴다 (조용히 버리지 않는다)
	public static String topicOf(String eventType) {
		String topic = TOPICS.get(eventType);
		if (topic == null) {
			throw new IllegalStateException("No topic for eventType: " + eventType);
		}
		return topic;
	}

	// 미디어는 {ownerType}:{ownerUuid}, 나머지는 대상 UUID (K-09)
	public static String keyOf(String eventType, String aggregateType, String aggregateUuid) {
		return MEDIA_TOPIC.equals(TOPICS.get(eventType)) ? aggregateType + ":" + aggregateUuid : aggregateUuid;
	}
}
