package com.nirvana.programtemple.temple.dto.response;

import java.util.List;

import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;

// 다른 도메인(프로그램)에 알려 주는 사찰의 활성 취소·환불 정책. 엔티티가 아니라 값만 담는다 (#86)
// 운영자 화면용 CancellationPolicyResponse 와 달리 프로그램 쪽 이름(policyUuid, version)을 쓴다
public record ActiveCancellationPolicyResponse(
	String policyUuid,
	int version,
	// 기한이 먼 구간부터
	List<CancellationPolicyRuleResponse> rules
) {

	public static ActiveCancellationPolicyResponse from(CancellationPolicySet set,
		List<CancellationPolicyRule> rules) {
		return new ActiveCancellationPolicyResponse(
			set.getUuid(),
			set.getVersionNo(),
			rules.stream().map(CancellationPolicyRuleResponse::from).toList());
	}
}
