package com.nirvana.programtemple.temple.dto.response;

import java.util.UUID;

import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;

// Auth 에 돌려주는 심사 접수 결과. Auth 가 가입 응답에 이 UUID 를 담는다
public record OperatorReviewIntakeResponse(UUID approvalRequestUuid) {

	public static OperatorReviewIntakeResponse from(BusinessApprovalRequest request) {
		return new OperatorReviewIntakeResponse(UUID.fromString(request.getUuid()));
	}
}
