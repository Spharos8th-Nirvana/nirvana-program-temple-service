package com.nirvana.programtemple.passport.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.passport.entity.StampTemplateReference;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.event.BookingCompletedPayload;
import com.nirvana.programtemple.passport.repository.StampTemplateReferenceRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

// 이용완료(BookingCompleted)로 스탬프를 발급한다
// 정책: 사람·사찰당 1개, 도안 없는 사찰은 발급·소급 발급 없음, 패스포트는 처음 필요할 때 자동 생성
// 트랜잭션을 열지 않는다. 패스포트를 먼저 만든 뒤(PassportCommandService) 발급은 StampIssuer 의 트랜잭션에서 한다
@Slf4j
@Service
@RequiredArgsConstructor
public class StampIssueCommandService {

	private final StampTemplateReferenceRepository referenceRepository;
	private final PassportCommandService passportCommandService;
	private final StampIssuer stampIssuer;

	public void issue(String eventId, String eventType, BookingCompletedPayload payload) {
		Optional<StampTemplateReference> template = referenceRepository.findById(payload.templeUuid());
		if (template.isEmpty()) {
			// 도안이 없는 사찰은 발급하지 않고, 나중에 도안이 생겨도 거슬러 발급하지 않는다
			log.info("No stamp template for temple, skipped. templeUuid={}", payload.templeUuid());
			return;
		}
		UserPassport passport = passportCommandService.getOrCreate(UUID.fromString(payload.userUuid()));
		stampIssuer.issue(eventId, eventType, passport, template.get(), payload.bookingUuid());
	}
}
