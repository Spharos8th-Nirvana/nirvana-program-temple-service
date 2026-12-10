package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;

import lombok.RequiredArgsConstructor;

// 취소·환불 정책 조회 (#72). 지금은 사찰 운영자 화면용이다
// [미구현] 프로그램 상세의 환불 규정 노출(#61)은 연동 방식이 정해지면 따로 만든다
@Service
@RequiredArgsConstructor
public class CancellationPolicyQueryService {

	private final TempleReader templeReader;
	private final CancellationPolicySetRepository setRepository;
	private final CancellationPolicyRuleRepository ruleRepository;
	private final OperatorPermissionChecker permissionChecker;

	// 지금 적용 중인 정책. 아직 등록한 적이 없으면 CANCELLATION_POLICY_NOT_FOUND
	@TempleTransactional(readOnly = true)
	public CancellationPolicyResponse getActivePolicy(UUID templeUuid, UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_READ);
		Temple temple = templeReader.getTemple(templeUuid);
		CancellationPolicySet set = setRepository.findByTempleIdAndActiveTrue(temple.getId())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.CANCELLATION_POLICY_NOT_FOUND));
		return CancellationPolicyResponse.from(set,
			ruleRepository.findAllByPolicySetIdOrderByDeadlineDaysBeforeDesc(set.getId()));
	}
}
