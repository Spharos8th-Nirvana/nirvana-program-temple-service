package com.nirvana.programtemple.temple.service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.response.ActiveCancellationPolicyResponse;
import com.nirvana.programtemple.temple.dto.response.TempleBriefResponse;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 다른 도메인(프로그램 등)에 사찰 정보를 알려 주는 창구. 엔티티가 아니라 값만 돌려준다
// 서비스를 나누면 이 메서드들이 내부 HTTP API 가 된다
@Service
@RequiredArgsConstructor
@TempleTransactional(readOnly = true)
public class TempleInternalService {

	private final TempleRepository templeRepository;
	private final CancellationPolicySetRepository policySetRepository;
	private final CancellationPolicyRuleRepository policyRuleRepository;

	public boolean canHostPrograms(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.map(Temple::getStatus)
			.map(TempleStatus::canHostPrograms)
			.orElse(false);
	}

	// 사용자에게 이 사찰의 프로그램을 보여도 되는지 (#21)
	public boolean sellsPrograms(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.map(Temple::getStatus)
			.map(TempleStatus::sellsPrograms)
			.orElse(false);
	}

	// 프로그램을 보여도 되는 사찰 UUID. 사용자 프로그램 목록에서 거른다 (#21)
	// [임의] 사찰 수가 적어 UUID 목록으로 넘긴다. 사찰 상태 사본(templeGates)이 생기면 프로그램 쪽 조건으로 바꾼다
	public List<String> findProgramSellingTempleUuids() {
		return templeRepository.findUuidsByStatus(TempleStatus.PROGRAM_SELLING_STATUS);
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

	// 사찰의 활성 취소·환불 정책 (#86). 프로그램 등록 확인(PRG-P-021)과 상세 노출에 쓴다
	// 사찰이 없거나 정책을 등록한 적이 없으면 empty. 사용자 화면에서도 쓰므로 운영자 권한은 보지 않는다
	public Optional<ActiveCancellationPolicyResponse> getActiveCancellationPolicy(UUID templeUuid) {
		return templeRepository.findByUuid(templeUuid.toString())
			.flatMap(temple -> policySetRepository.findByTempleIdAndActiveTrue(temple.getId()))
			.map(set -> ActiveCancellationPolicyResponse.from(set,
				policyRuleRepository.findAllByPolicySetIdOrderByDeadlineDaysBeforeDesc(set.getId())));
	}
}
