package com.nirvana.programtemple.passport.service;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.passport.config.PassportTransactional;
import com.nirvana.programtemple.passport.entity.Stamp;
import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.repository.ProcessedEventRepository;
import com.nirvana.programtemple.passport.repository.StampRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 스탬프 한 장을 저장한다. 이벤트 중복 기록과 스탬프 저장을 한 트랜잭션에 묶는다
// StampIssueCommandService 가 패스포트를 먼저 만든 뒤 부른다. 패스포트 생성 충돌이 이 트랜잭션을 망가뜨리지 않게 나눴다
@Slf4j
@Component
@RequiredArgsConstructor
public class StampIssuer {

	private final StampRepository stampRepository;
	private final ProcessedEventRepository processedEventRepository;

	// 처음 보는 이벤트이고 이 사찰·예약의 스탬프가 아직 없을 때만 발급한다. 발급했으면 true
	// 같은 사찰의 스탬프를 동시에 두 장 만들면 유니크 키(passportId, templeUuid)가 막고, 실패한 쪽은 다시 시도해 중복으로 건너뛴다
	@PassportTransactional
	public boolean issue(String eventId, String eventType, UserPassport passport, StampTemplateReference template,
		String bookingUuid) {
		if (processedEventRepository.markProcessed(eventId, eventType, UtcDateTimes.now()) == 0) {
			log.info("Duplicate event ignored. eventId={}", eventId);
			return false;
		}
		if (stampRepository.existsByPassportIdAndTempleUuid(passport.getId(), template.getTempleUuid())
			|| stampRepository.existsByBookingUuid(bookingUuid)) {
			log.info("Stamp already issued. templeUuid={}", template.getTempleUuid());
			return false;
		}
		stampRepository.save(Stamp.issue(passport, template, bookingUuid, eventId));
		return true;
	}
}
