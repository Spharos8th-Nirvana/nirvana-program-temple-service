package com.nirvana.programtemple.temple.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// 취소 구간 한 줄: 이용일 deadlineDaysBefore 일 전까지 취소하면 refundRate % 환불. 0일 전은 당일이다
public record CancellationPolicyRuleRequest(
	@NotNull @Min(TempleInputLimits.POLICY_DEADLINE_DAYS_MIN) Integer deadlineDaysBefore,
	@NotNull @Min(TempleInputLimits.REFUND_RATE_MIN) @Max(TempleInputLimits.REFUND_RATE_MAX) Integer refundRate
) {
}
