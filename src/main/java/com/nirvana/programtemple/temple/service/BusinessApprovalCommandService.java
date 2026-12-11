package com.nirvana.programtemple.temple.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.event.OwnerReviewRequestedPayload;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

import lombok.RequiredArgsConstructor;

// 사업자 승인 신청·승인·반려. 1차 자동 검증 없이 모두 관리자 수동 승인으로 처리한다 (12/03 결정)
@Service
@RequiredArgsConstructor
public class BusinessApprovalCommandService {

	private final BusinessApprovalRequestRepository approvalRequestRepository;
	private final BusinessApprovalReader approvalReader;
	private final BusinessReviewEventRecorder reviewEventRecorder;

	// Auth 의 운영자 가입 신청(Kafka)을 심사 대상으로 접수하고, 접수 결과(OwnerReviewSubmitted)를 outbox 에 남긴다
	// 같은 가입 신청(applicationUuid)이 다시 오면 처음 접수한 건으로 결과만 다시 남긴다 (Kafka 재전달 대비)
	@TempleTransactional
	public BusinessApprovalRequest receive(OwnerReviewRequestedPayload payload) {
		Optional<BusinessApprovalRequest> existing = approvalRequestRepository
			.findByApplicationUuid(payload.applicationUuid());
		if (existing.isPresent()) {
			reviewEventRecorder.recordSubmitted(existing.get());
			return existing.get();
		}
		BusinessApprovalRequest candidate = payload.toEntity();
		validateReceivable(candidate);
		BusinessApprovalRequest saved = approvalRequestRepository.save(candidate);
		reviewEventRecorder.recordSubmitted(saved);
		return saved;
	}

	// [권한] 요청자가 플랫폼 관리자(SUPER_ADMIN)인지 아직 확인하지 않는다
	@TempleTransactional
	public BusinessApprovalResponse approve(UUID approvalRequestUuid, UUID adminUuid) {
		BusinessApprovalRequest approvalRequest = approvalReader.getForReview(approvalRequestUuid);
		approvalRequest.approve(adminUuid.toString());
		approvalRequestRepository.flush();
		// 운영자 계정 활성화는 BusinessApproved 이벤트를 받은 Auth 가 처리한다
		reviewEventRecorder.recordApproved(approvalRequest);
		return BusinessApprovalResponse.from(approvalRequest);
	}

	// [권한] 요청자가 플랫폼 관리자(SUPER_ADMIN)인지 아직 확인하지 않는다
	@TempleTransactional
	public BusinessApprovalResponse reject(UUID approvalRequestUuid, RejectBusinessApprovalRequest request,
		UUID adminUuid) {
		BusinessApprovalRequest approvalRequest = approvalReader.getForReview(approvalRequestUuid);
		approvalRequest.reject(adminUuid.toString(), request.rejectReason());
		approvalRequestRepository.flush();
		reviewEventRecorder.recordRejected(approvalRequest);
		return BusinessApprovalResponse.from(approvalRequest);
	}

	// 반려된 운영자는 다시 신청할 수 있다
	private void validateReceivable(BusinessApprovalRequest candidate) {
		String operatorUuid = candidate.getOperatorUuid();
		// [임의] 이미 승인된 운영자는 다시 신청하지 않는다 (사업자 정보 변경은 이번 범위 밖, TD-07 A)
		if (approvalRequestRepository.existsByOperatorUuidAndStatus(operatorUuid, ApprovalStatus.APPROVED)) {
			throw new BusinessException(TempleErrorCode.OPERATOR_ALREADY_APPROVED);
		}
		// [임의] 같은 번호로 이미 승인된 사업자가 있으면 막는다
		if (approvalRequestRepository.existsByRegistrationTypeAndRegistrationNumberAndStatus(
			candidate.getRegistrationType(), candidate.getRegistrationNumber(), ApprovalStatus.APPROVED)) {
			throw new BusinessException(TempleErrorCode.BUSINESS_ALREADY_APPROVED);
		}
		// 다른 가입 신청이 이미 심사 중이면 새로 받지 않는다 (운영자당 대기 1건)
		if (approvalRequestRepository.existsByOperatorUuidAndStatus(operatorUuid, ApprovalStatus.PENDING)) {
			throw new BusinessException(TempleErrorCode.APPROVAL_REQUEST_ALREADY_PENDING);
		}
	}
}
