package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.BusinessApprovalInputLimits.REJECT_REASON_MAX;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 반려 사유는 필수 (DDL: REJECTED 일 때 필수)
public record RejectBusinessApprovalRequest(
	@NotBlank @Size(max = REJECT_REASON_MAX) String rejectReason
) {
}
