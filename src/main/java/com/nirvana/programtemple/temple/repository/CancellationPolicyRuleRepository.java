package com.nirvana.programtemple.temple.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nirvana.programtemple.temple.entity.CancellationPolicyRule;

public interface CancellationPolicyRuleRepository extends JpaRepository<CancellationPolicyRule, Long> {

	// 기한이 먼 구간부터
	List<CancellationPolicyRule> findAllByPolicySetIdOrderByDeadlineDaysBeforeDesc(Long policySetId);
}
