package com.nirvana.programtemple.passport.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.passport.config.PassportTransactional;
import com.nirvana.programtemple.passport.dto.response.PassportResponse;
import com.nirvana.programtemple.passport.dto.response.StampResponse;
import com.nirvana.programtemple.passport.entity.UserPassport;
import com.nirvana.programtemple.passport.exception.PassportErrorCode;
import com.nirvana.programtemple.passport.repository.StampRepository;

import lombok.RequiredArgsConstructor;

// 내 패스포트·스탬프 조회
// [임시] 조회 DB 반영 전. passport_query 가 채워지기 전까지 원본 스키마(nirvana_passport)를 직접 읽는다
@Service
@RequiredArgsConstructor
public class PassportQueryService {

	private final PassportCommandService passportCommandService;
	private final StampRepository stampRepository;

	// 내 패스포트. 없으면 만든 뒤 돌려준다
	public PassportResponse getMyPassport(UUID userUuid) {
		UserPassport passport = passportCommandService.getOrCreate(userUuid);
		return PassportResponse.of(passport, stampRepository.countByUserUuid(userUuid.toString()));
	}

	// 내 스탬프 목록. 최근에 받은 순
	@PassportTransactional(readOnly = true)
	public List<StampResponse> listMyStamps(UUID userUuid) {
		return StampResponse.listOf(stampRepository.findByUserUuidOrderByIssuedAtDesc(userUuid.toString()));
	}

	// 내 스탬프 한 장. 남의 스탬프는 있는지도 알리지 않으려고 STAMP_NOT_FOUND 로 답한다
	@PassportTransactional(readOnly = true)
	public StampResponse getMyStamp(UUID userUuid, UUID stampUuid) {
		return stampRepository.findByUuidAndUserUuid(stampUuid.toString(), userUuid.toString())
			.map(StampResponse::of)
			.orElseThrow(() -> new BusinessException(PassportErrorCode.STAMP_NOT_FOUND));
	}
}
