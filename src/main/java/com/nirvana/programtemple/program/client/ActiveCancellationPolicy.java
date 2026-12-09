package com.nirvana.programtemple.program.client;

import java.util.List;

// 사찰의 활성 취소·환불 정책 (사찰 소유). 프로그램은 등록 확인과 상세 노출에만 쓴다
// rules 는 기한이 먼 구간부터: 이용일 deadlineDaysBefore 일 전까지 취소하면 refundRate % 환불
public record ActiveCancellationPolicy(
	String policyUuid,
	int version,
	List<Rule> rules
) {

	public record Rule(
		int deadlineDaysBefore,
		int refundRate
	) {
	}
}
