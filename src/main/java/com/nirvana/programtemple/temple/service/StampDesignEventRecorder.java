package com.nirvana.programtemple.temple.service;

import static com.nirvana.programtemple.common.outbox.OutboxMessageFactory.fields;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.outbox.OutboxMessageFactory;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleOutboxEvent;
import com.nirvana.programtemple.temple.repository.TempleOutboxEventRepository;

import lombok.RequiredArgsConstructor;

// 스탬프 도안 활성화 이벤트를 outboxEvents 에 저장한다 (#27). 활성화하는 트랜잭션 안에서 불러야 한다
// [임의] 통합본에 이 이벤트가 없어 이름·토픽·payload 를 정했다. passport 가 stampTemplateReferences 사본을 만든다
// 키는 templeUuid 다. 사찰당 활성 도안은 하나라 같은 사찰의 도안 순서가 보장된다
// sourceVersion 은 사찰 행 version 이다. 도안을 바꾸는 트랜잭션이 사찰 행을 잠가 올리므로(findByUuidForVersionIncrement) 순서가 된다
@Component
@RequiredArgsConstructor
public class StampDesignEventRecorder {

	static final String AGGREGATE_TYPE = "STAMP_TEMPLATE";

	private final OutboxMessageFactory messageFactory;
	private final TempleOutboxEventRepository outboxRepository;

	public void recordActivated(Temple temple, StampDesign design) {
		outboxRepository.save(new TempleOutboxEvent(messageFactory.create(
			AGGREGATE_TYPE, temple.getUuid(), "StampTemplateActivated", fields(
				"templeUuid", temple.getUuid(),
				"templateUuid", design.getUuid(),
				"versionNo", design.getVersionNo(),
				"name", design.getName(),
				"mediaUuid", design.getMediaUuid(),
				"sourceVersion", sourceVersion(temple)))));
	}

	// 저장 전 엔티티(테스트)는 version 이 비어 있다
	private static long sourceVersion(Temple temple) {
		return temple.getVersion() == null ? 0 : temple.getVersion();
	}
}
