package com.nirvana.programtemple.program.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

import com.nirvana.programtemple.temple.event.TempleChanged;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 사찰 변경이 커밋된 뒤에 templeGates 사본을 맞춘다 (#22)
// 사찰 변경은 이미 끝났으므로, 사본 반영이 실패해도 사찰 API 응답은 실패로 만들지 않는다
// [미구현] 실패하면 사본이 늦은 채로 남는다. Kafka(TempleUpserted, #37)의 재시도로 바꿀 때 해결한다
@Slf4j
@Component
@RequiredArgsConstructor
public class TempleGateSyncListener {

	private final TempleGateSynchronizer synchronizer;

	@TransactionalEventListener
	public void onTempleChanged(TempleChanged event) {
		try {
			synchronizer.apply(event);
		} catch (RuntimeException e) {
			log.error("Failed to sync temple gate. temple={}, version={}", event.templeUuid(), event.sourceVersion(),
				e);
		}
	}
}
