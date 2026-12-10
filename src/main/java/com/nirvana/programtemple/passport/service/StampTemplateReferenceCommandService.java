package com.nirvana.programtemple.passport.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.passport.config.PassportTransactional;
import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.event.StampTemplateActivatedPayload;
import com.nirvana.programtemple.passport.repository.ProcessedEventRepository;
import com.nirvana.programtemple.passport.repository.StampTemplateReferenceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// StampTemplateActivated 로 사찰의 활성 도안 사본을 만들거나 갱신한다
@Slf4j
@Service
@RequiredArgsConstructor
public class StampTemplateReferenceCommandService {

	private final StampTemplateReferenceRepository referenceRepository;
	private final ProcessedEventRepository processedEventRepository;

	// 같은 이벤트는 한 번만, 이미 반영한 것보다 오래된 변경은 무시한다
	@PassportTransactional
	public void apply(String eventId, String eventType, StampTemplateActivatedPayload payload) {
		if (processedEventRepository.markProcessed(eventId, eventType, UtcDateTimes.now()) == 0) {
			log.info("Duplicate event ignored. eventId={}", eventId);
			return;
		}
		Optional<StampTemplateReference> existing = referenceRepository.findById(payload.templeUuid());
		if (existing.isEmpty()) {
			referenceRepository.save(StampTemplateReference.of(payload.templeUuid(), payload.templateUuid(),
				payload.name(), payload.mediaUuid(), payload.sourceVersion()));
			return;
		}
		boolean applied = existing.get().applyIfNewer(payload.templateUuid(), payload.name(), payload.mediaUuid(),
			payload.sourceVersion());
		if (!applied) {
			log.info("Older stamp template ignored. templeUuid={} sourceVersion={}", payload.templeUuid(),
				payload.sourceVersion());
		}
	}
}
