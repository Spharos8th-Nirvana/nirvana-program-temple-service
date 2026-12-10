package com.nirvana.programtemple.temple.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

import lombok.RequiredArgsConstructor;

// 사찰 이미지 연결·해제 이벤트(MediaAttached 25번, MediaDetached 26번)를 outboxEvents 에 저장한다 (#25)
// 토픽 nirvana.media.media-lifecycle, 레코드 키 TEMPLE:{templeUuid} 는 발행기(#23)가 aggregateType·aggregateUuid 로 만든다
// 사찰 이미지를 바꾸는 트랜잭션 안에서 불러야 한다. 이미지를 바꾸는 사람은 운영자뿐이라 actorType 은 OPERATOR 다
@Component
@RequiredArgsConstructor
public class TempleMediaEventRecorder {

	private static final String OWNER_TYPE = "TEMPLE";
	private static final String ACTOR_TYPE = "OPERATOR";

	private final OutboxMessageFactory messageFactory;
	private final TempleOutboxEventRepository outboxRepository;

	// 새로 붙은 사진만 담는다. 없으면 저장하지 않는다
	public void recordAttached(Temple temple, Collection<String> mediaUuids, UUID operatorUuid) {
		record(temple, "MediaAttached", mediaUuids, operatorUuid);
	}

	// 빠진 사진만 담는다. 없으면 저장하지 않는다
	public void recordDetached(Temple temple, Collection<String> mediaUuids, UUID operatorUuid) {
		record(temple, "MediaDetached", mediaUuids, operatorUuid);
	}

	private void record(Temple temple, String eventType, Collection<String> mediaUuids, UUID operatorUuid) {
		if (mediaUuids.isEmpty()) {
			return;
		}
		List<String> sorted = mediaUuids.stream().sorted().toList();
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			TempleEventRecorder.AGGREGATE_TYPE, temple.getUuid(), eventType, fields(
				"mediaUuids", sorted,
				"ownerType", OWNER_TYPE,
				"ownerUuid", temple.getUuid(),
				"actorUuid", operatorUuid.toString(),
				"actorType", ACTOR_TYPE))));
	}
}
