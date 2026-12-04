package com.nirvana.programtemple.temple.dto.request;

import com.nirvana.programtemple.temple.entity.ApprovalStatus;

// 관리자 승인 신청 목록 조건. ?status=PENDING (없으면 전체)
public record AdminBusinessApprovalSearchRequest(
	ApprovalStatus status
) {
}
