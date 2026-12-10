package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;

public record CancellationPolicyRuleResponse(
	int deadlineDaysBefore,
	int refundRate
) {

	public static CancellationPolicyRuleResponse from(CancellationPolicyRule rule) {
		return new CancellationPolicyRuleResponse(rule.getDeadlineDaysBefore(), rule.getRefundRate());
	}
}
