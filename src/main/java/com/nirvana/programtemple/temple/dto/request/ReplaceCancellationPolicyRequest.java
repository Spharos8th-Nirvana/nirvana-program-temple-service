package com.nirvana.programtemple.temple.dto.request;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 정책 전체를 새 버전으로 저장한다. 구간 순서·환불 비율의 높낮이는 사찰이 정한다 (12/9 결정)
public record ReplaceCancellationPolicyRequest(
	@NotEmpty @Size(max = TempleInputLimits.POLICY_RULES_MAX) List<@Valid @NotNull CancellationPolicyRuleRequest> rules
) {
}
