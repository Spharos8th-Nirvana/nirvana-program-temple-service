package com.nirvana.programtemple.temple.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

import lombok.RequiredArgsConstructor;

// 승인 신청 한 건을 찾고, 없으면 APPROVAL_REQUEST_NOT_FOUND 를 던진다
@Component
@RequiredArgsConstructor
public class BusinessApprovalReader {

	private final BusinessApprovalRequestRepository approvalRequestRepository;

	public BusinessApprovalRequest getRequest(UUID approvalRequestUuid) {
		return approvalRequestRepository.findByUuid(approvalRequestUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.APPROVAL_REQUEST_NOT_FOUND));
	}

	// 승인·반려용. 행을 잠그고 읽는다
	public BusinessApprovalRequest getForReview(UUID approvalRequestUuid) {
		return approvalRequestRepository.findForReviewByUuid(approvalRequestUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.APPROVAL_REQUEST_NOT_FOUND));
	}

	// 운영자의 가장 최근 신청
	public BusinessApprovalRequest getLatestOf(UUID operatorUuid) {
		return approvalRequestRepository.findFirstByOperatorUuidOrderByIdDesc(operatorUuid.toString())
			.orElseThrow(() -> new BusinessException(TempleErrorCode.APPROVAL_REQUEST_NOT_FOUND));
	}

	// 사찰 등록에 쓸 승인 완료 신청. 없으면 사찰을 등록할 수 없다
	public BusinessApprovalRequest getApprovedOf(UUID operatorUuid) {
		return approvalRequestRepository
			.findFirstByOperatorUuidAndStatusOrderByIdDesc(operatorUuid.toString(), ApprovalStatus.APPROVED)
			.orElseThrow(() -> new BusinessException(TempleErrorCode.BUSINESS_NOT_APPROVED));
	}
}
