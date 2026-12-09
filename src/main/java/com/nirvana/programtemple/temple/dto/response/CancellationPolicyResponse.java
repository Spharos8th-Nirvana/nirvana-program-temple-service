package com.nirvana.programtemple.temple.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;
import com.nirvana.programtemple.temple.entity.CancellationPolicySet;

public record CancellationPolicyResponse(
	String policySetUuid,
	int versionNo,
	LocalDateTime createdAt,
	List<CancellationPolicyRuleResponse> rules
) {

	public static CancellationPolicyResponse from(CancellationPolicySet set, List<CancellationPolicyRule> rules) {
		return new CancellationPolicyResponse(
			set.getUuid(),
			set.getVersionNo(),
			set.getCreatedAt(),
			rules.stream().map(CancellationPolicyRuleResponse::from).toList());
	}
}
