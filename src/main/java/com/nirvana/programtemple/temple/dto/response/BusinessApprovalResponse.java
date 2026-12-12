package com.nirvana.programtemple.temple.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

// 신청한 운영자 본인과 관리자만 받는 응답이다. 사용자 화면에는 사업자 번호를 내보내지 않는다
public record BusinessApprovalResponse(
	String approvalRequestUuid,
	String operatorUuid,
	RegistrationType registrationType,
	String registrationNumber,
	String businessName,
	String representativeName,
	LocalDate openingDate,
	String certificateMediaUuid,
	List<String> fileUuids,
	ApprovalStatus status,
	String rejectReason,
	Instant reviewedAt,
	Instant createdAt
) {

	public static BusinessApprovalResponse from(BusinessApprovalRequest request) {
		return new BusinessApprovalResponse(
			request.getUuid(),
			request.getOperatorUuid(),
			request.getRegistrationType(),
			request.getRegistrationNumber(),
			request.getBusinessName(),
			request.getRepresentativeName(),
			request.getOpeningDate(),
			request.getCertificateMediaUuid(),
			fileUuidsOf(request),
			request.getStatus(),
			request.getRejectReason(),
			UtcDateTimes.toInstant(request.getReviewedAt()),
			UtcDateTimes.toInstant(request.getCreatedAt()));
	}

	// 옛 신청은 fileUuids 가 없어 대표 파일 하나만 있으면 그것을 목록으로 돌려준다
	private static List<String> fileUuidsOf(BusinessApprovalRequest request) {
		if (request.getFileUuids() != null) {
			return request.getFileUuids();
		}
		return request.getCertificateMediaUuid() == null ? List.of() : List.of(request.getCertificateMediaUuid());
	}
}
