package com.nirvana.programtemple.temple.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.dto.request.CancellationPolicyRuleRequest;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

// 취소 정책 구간 검사. 값 범위·개수는 요청 DTO 가 보고, 여기서는 구간끼리의 관계만 본다
// 기한이 가까울수록 환불 비율이 낮은지는 보지 않는다. 사찰이 자유롭게 정한다 (12/9 결정)
@Component
public class CancellationPolicyValidator {

	// 같은 기한(일 전)이 두 줄이면 DDL 유니크 키에 걸리므로 먼저 막는다
	public void validate(List<CancellationPolicyRuleRequest> rules) {
		Set<Integer> days = new HashSet<>();
		for (CancellationPolicyRuleRequest rule : rules) {
			if (!days.add(rule.deadlineDaysBefore())) {
				throw new BusinessException(TempleErrorCode.DUPLICATE_POLICY_DEADLINE);
			}
		}
	}
}
