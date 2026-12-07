package com.nirvana.programtemple.temple.service;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.response.TempleBriefResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 다른 도메인(프로그램 등)에 사찰 정보를 알려 주는 창구. 엔티티가 아니라 값만 돌려준다
// 서비스를 나누면 이 메서드들이 내부 HTTP API 가 된다
@Service
@RequiredArgsConstructor
@TempleTransactional(readOnly = true)
public class TempleInternalService {

	private final TempleRepository templeRepository;

	public boolean canHostPrograms(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.map(Temple::getStatus)
			.map(TempleStatus::canHostPrograms)
			.orElse(false);
	}

	// 사찰 등록자(OWNER) 운영자 UUID. 사찰이 없으면 TEMPLE_NOT_FOUND
	public String getOwnerUuid(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.map(Temple::getCreatedBy)
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 운영자의 내 사찰 UUID. 사찰이 없으면 TEMPLE_NOT_FOUND
	// [미구현] 지금은 사찰 등록자(OWNER)만 찾는다. 직원은 Member 소속 조회(MEM-21) 연동 후 찾는다 (#42)
	public UUID getMyTempleUuid(UUID operatorUuid) {
		return templeRepository.findFirstByCreatedByOrderByIdAsc(operatorUuid.toString())
			.map(temple -> UUID.fromString(temple.getUuid()))
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 사찰 요약 여러 건. 없는(삭제된) 사찰은 빠진다
	public List<TempleBriefResponse> getTempleBriefs(Collection<String> templeUuids) {
		if (templeUuids.isEmpty()) {
			return List.of();
		}
		return templeRepository.findAllByUuidIn(templeUuids).stream()
			.map(TempleBriefResponse::from)
			.toList();
	}

	// 지역·사찰명(LIKE 패턴) 조건에 맞는 사찰 UUID. 프로그램 검색에서 쓴다
	public List<String> findTempleUuids(String region, String keywordPattern) {
		return templeRepository.findUuidsByRegionAndName(region, keywordPattern);
	}
}
