package com.nirvana.programtemple.temple.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import java.util.Map;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

import lombok.RequiredArgsConstructor;

// 사찰 이벤트를 nirvana_temple.outboxEvents 에 저장한다. 사찰 변경과 같은 트랜잭션에서 불러야 한다
// 토픽은 OutboxTopics 가 이벤트 이름으로 정한다: TempleUpserted → nirvana.temple.temple-upserted,
// TempleStatusChanged → nirvana.temple.temple-status-changed. 파티션 키 templeUuid. sourceVersion 은 temples.version
// 변경이 DB 에 반영된 뒤(flush 후) 불러야 sourceVersion 이 맞다
@Component
@RequiredArgsConstructor
public class TempleEventRecorder {

	static final String AGGREGATE_TYPE = "TEMPLE";
	private static final String CHANGED_BY_OWNER = "OWNER";

	private final OutboxMessageFactory messageFactory;
	private final TempleOutboxEventRepository outboxRepository;
	private final TempleImageReader imageReader;

	// 등록·정보 수정 (#37, TEM-R-007). Member 는 ownerOperatorUuid 로 OWNER 소속을 만든다 (MEM-36)
	// [임의] 카탈로그 사찰 카드(13_catalog_query temples)에 쓰는 칸을 같이 담는다 (#55)
	public void recordUpserted(Temple temple) {
		record(temple, "TempleUpserted", fields(
			"templeUuid", temple.getUuid(),
			"ownerOperatorUuid", temple.getCreatedBy(),
			"name", temple.getName(),
			"regionCode", temple.getRegion(),
			"postalCode", temple.getPostalCode(),
			"address", temple.getAddress(),
			"addressDetail", temple.getAddressDetail(),
			"latitude", temple.getLatitude(),
			"longitude", temple.getLongitude(),
			"contactNumber", temple.getContactNumber(),
			"introduction", temple.getIntroduction(),
			"facilities", temple.getFacilities(),
			"status", temple.getStatus().name(),
			"statusChanging", Boolean.TRUE.equals(temple.getStatusChanging()),
			"maxConcurrentCapacity", temple.getMaxConcurrentCapacity(),
			"thumbnailUrl", imageReader.thumbnailUrlOf(temple),
			"sourceVersion", sourceVersion(temple)));
	}

	// 상태 변경 (통합본 19번, TEM-S-007). 같은 트랜잭션에서 recordUpserted(7번)도 함께 저장해야 sourceVersion 이 같다
	// [미구현] 관리자 상태 변경 API 가 없어 changedByType 은 OWNER 뿐이다. 생기면 호출하는 쪽이 ADMIN 을 넘긴다
	public void recordStatusChanged(Temple temple, TempleStatus beforeStatus, String reason) {
		record(temple, "TempleStatusChanged", fields(
			"templeUuid", temple.getUuid(),
			"beforeStatus", beforeStatus.name(),
			"status", temple.getStatus().name(),
			"statusChanging", Boolean.TRUE.equals(temple.getStatusChanging()),
			"changedByType", CHANGED_BY_OWNER,
			"reason", reason,
			"sourceVersion", sourceVersion(temple)));
	}

	private void record(Temple temple, String eventType, Map<String, Object> eventFields) {
		outboxRepository.save(new TempleOutboxEvent(
			messageFactory.create(AGGREGATE_TYPE, temple.getUuid(), eventType, eventFields)));
	}

	// 저장 전 엔티티(테스트)는 version 이 비어 있다
	private static long sourceVersion(Temple temple) {
		return temple.getVersion() == null ? 0 : temple.getVersion();
	}
}
