package com.nirvana.programtemple.temple.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 정책 묶음의 한 구간: 이용일 며칠 전까지 몇 % 환불. 만든 뒤 고치지 않는다 (DDL)
@Entity
@Table(name = "cancellationPolicyRules", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CancellationPolicyRule {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(updatable = false)
	private Long policySetId;

	@Column(updatable = false)
	private Integer deadlineDaysBefore;

	@Column(updatable = false)
	private Integer refundRate;

	@Builder
	private CancellationPolicyRule(Long policySetId, Integer deadlineDaysBefore, Integer refundRate) {
		this.policySetId = policySetId;
		this.deadlineDaysBefore = deadlineDaysBefore;
		this.refundRate = refundRate;
	}
}
