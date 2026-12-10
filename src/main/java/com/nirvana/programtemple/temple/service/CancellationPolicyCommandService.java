package com.nirvana.programtemple.temple.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.authorization.OperatorPermissionChecker;
import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.ReplaceCancellationPolicyRequest;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.CancellationPolicyRuleRepository;
import com.nirvana.programtemple.temple.repository.CancellationPolicySetRepository;
import com.nirvana.programtemple.temple.repository.TempleRepository;

import lombok.RequiredArgsConstructor;

// 취소·환불 정책 저장 (#72, TEM-P). 정책은 사찰 소유이고 OWNER 만 바꾼다 (12/7 확정)
// 바꿀 때마다 새 버전(versionNo + 1)을 만들고 이전 버전은 그대로 둔다. 예약은 policySetUuid 로 그 시점 정책을 가리킨다
// [권한] 사찰 정보 수정과 같은 OWNER 전용 작업이다 (TEM-U-001)
@Service
@RequiredArgsConstructor
public class CancellationPolicyCommandService {

	private final TempleRepository templeRepository;
	private final CancellationPolicySetRepository setRepository;
	private final CancellationPolicyRuleRepository ruleRepository;
	private final CancellationPolicyValidator validator;
	private final OperatorPermissionChecker permissionChecker;
	private final CancellationPolicyEventRecorder eventRecorder;

	// 새 버전을 활성으로 저장한다. 처음 저장이면 1 버전
	@TempleTransactional
	public CancellationPolicyResponse replacePolicy(UUID templeUuid, ReplaceCancellationPolicyRequest request,
		UUID operatorUuid) {
		permissionChecker.check(operatorUuid, templeUuid, OperatorAction.TEMPLE_UPDATE);
		validator.validate(request.rules());

		Temple temple = getTempleLocked(templeUuid);
		int nextVersionNo = setRepository.findMaxVersionNo(temple.getId()) + 1;
		setRepository.deactivateAllByTempleId(temple.getId());
		CancellationPolicySet set = setRepository.save(CancellationPolicySet.builder()
			.templeId(temple.getId())
			.versionNo(nextVersionNo)
			.createdBy(operatorUuid.toString())
			.build());
		List<CancellationPolicyRule> rules = ruleRepository.saveAll(request.rules().stream()
			.map(rule -> CancellationPolicyRule.builder()
				.policySetId(set.getId())
				.deadlineDaysBefore(rule.deadlineDaysBefore())
				.refundRate(rule.refundRate())
				.build())
			.toList());

		temple.activatePolicySet(set.getUuid(), operatorUuid.toString());
		eventRecorder.recordActivated(temple, set, rules);
		return CancellationPolicyResponse.from(set, sortedByDeadline(rules));
	}

	// 같은 사찰에 동시에 저장하면 버전 번호·활성 유니크 키가 부딪히므로 사찰 행을 쓰기 잠금으로 잡는다
	private Temple getTempleLocked(UUID templeUuid) {
		return templeRepository.findByUuidForVersionIncrement(templeUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.TEMPLE_NOT_FOUND));
	}

	// 응답은 기한이 먼 구간부터 (조회와 같은 순서)
	private List<CancellationPolicyRule> sortedByDeadline(List<CancellationPolicyRule> rules) {
		return rules.stream()
			.sorted((a, b) -> Integer.compare(b.getDeadlineDaysBefore(), a.getDeadlineDaysBefore()))
			.toList();
	}
}
