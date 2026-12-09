package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.dto.request.CancellationPolicyRuleRequest;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

class CancellationPolicyValidatorTest {

	private final CancellationPolicyValidator validator = new CancellationPolicyValidator();

	@Test
	void validate_withDuplicatedDeadline_throwsDuplicatePolicyDeadline() {
		List<CancellationPolicyRuleRequest> rules = List.of(rule(7, 100), rule(3, 50), rule(7, 0));

		assertThatThrownBy(() -> validator.validate(rules))
			.isInstanceOfSatisfying(BusinessException.class,
				e -> org.assertj.core.api.Assertions.assertThat(e.getErrorCode())
					.isEqualTo(TempleErrorCode.DUPLICATE_POLICY_DEADLINE));
	}

	@Test
	void validate_withIncreasingRefundTowardsDeadline_isAllowed() {
		// 기한이 가까울수록 환불이 높아도 사찰이 정한 것이라 막지 않는다
		assertThatCode(() -> validator.validate(List.of(rule(7, 0), rule(3, 100), rule(0, 50))))
			.doesNotThrowAnyException();
	}

	private CancellationPolicyRuleRequest rule(int days, int rate) {
		return new CancellationPolicyRuleRequest(days, rate);
	}
}
