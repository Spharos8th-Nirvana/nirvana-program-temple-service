package com.nirvana.programtemple.program.event;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.entity.TempleGateStatus;
import com.nirvana.programtemple.program.repository.TempleGateRepository;
import com.nirvana.programtemple.temple.event.TempleChanged;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 사찰 변경 하나를 templeGates 에 반영한다. 없으면 만들고, 있으면 더 새 변경일 때만 덮어쓴다
// 사찰 트랜잭션이 끝난 뒤 불리므로 프로그램 DB 트랜잭션을 새로 연다
@Slf4j
@Component
@RequiredArgsConstructor
public class TempleGateSynchronizer {

	private final TempleGateRepository gateRepository;

	@ProgramTransactional(propagation = Propagation.REQUIRES_NEW)
	public void apply(TempleChanged event) {
		TempleGateStatus status = TempleGateStatus.valueOf(event.status());
		gateRepository.findById(event.templeUuid()).ifPresentOrElse(
			gate -> {
				boolean applied = gate.applyIfNewer(event.templeName(), status, event.statusChanging(),
					event.maxConcurrentCapacity(), event.sourceVersion());
				if (!applied) {
					log.info("Ignored stale temple change. temple={}, version={}", event.templeUuid(),
						event.sourceVersion());
				}
			},
			() -> gateRepository.save(TempleGate.of(event.templeUuid(), event.templeName(), status,
				event.statusChanging(), event.maxConcurrentCapacity(), event.sourceVersion())));
	}
}
