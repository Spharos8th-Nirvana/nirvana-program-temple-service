package com.nirvana.programtemple.temple.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.client.MediaAttachability;
import com.nirvana.programtemple.temple.client.MediaClient;
import com.nirvana.programtemple.temple.config.TempleTransactional;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.request.OperatorReviewIntakeRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.dto.response.OperatorReviewIntakeResponse;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

import lombok.RequiredArgsConstructor;

// 사업자 승인 신청·승인·반려. 1차 자동 검증 없이 모두 관리자 수동 승인으로 처리한다 (12/03 결정)
@Service
@RequiredArgsConstructor
public class BusinessApprovalCommandService {

	private final BusinessApprovalRequestRepository approvalRequestRepository;
	private final BusinessApprovalReader approvalReader;
	private final MediaClient mediaClient;
	private final BusinessReviewEventRecorder reviewEventRecorder;

	// Auth 의 운영자 가입 신청을 심사 대상으로 접수한다 (#70)
	// 같은 운영자·같은 내용으로 다시 오면 처음 접수한 신청을 그대로 돌려준다 (Auth 재시도 대비)
	@TempleTransactional
	public OperatorReviewIntakeResponse receive(OperatorReviewIntakeRequest request) {
		BusinessApprovalRequest candidate = request.toEntity();
		Optional<BusinessApprovalRequest> pending = approvalRequestRepository
			.findFirstByOperatorUuidAndStatusOrderByIdDesc(candidate.getOperatorUuid(), ApprovalStatus.PENDING);
		if (pending.isPresent()) {
			return receivePending(pending.get(), candidate);
		}
		validateReceivable(request, candidate.getOperatorUuid());
		validateCertificate(request);
		return OperatorReviewIntakeResponse.from(approvalRequestRepository.save(candidate));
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

	private OperatorReviewIntakeResponse receivePending(BusinessApprovalRequest pending,
		BusinessApprovalRequest candidate) {
		if (!pending.hasSameApplicationAs(candidate)) {
			throw new BusinessException(TempleErrorCode.APPROVAL_REQUEST_CONTENT_CONFLICT);
		}
		return OperatorReviewIntakeResponse.from(pending);
	}

	// 증빙 파일은 신청자가 올린, 아직 어디에도 연결되지 않은 파일이어야 한다. Media 가 응답하지 않으면 접수하지 않는다
	// [임의] 가입 전에는 로그인 상태가 아니라 업로드 주체를 operatorUuid 로 본다 (Media·Auth 확인 필요, #107)
	private void validateCertificate(OperatorReviewIntakeRequest request) {
		if (request.certificateMediaUuid() == null) {
			return;
		}
		MediaAttachability result = mediaClient.checkAttachable(request.operatorUuid(),
			List.of(request.certificateMediaUuid()));
		if (!result.attachable()) {
			throw new BusinessException(TempleErrorCode.CERTIFICATE_MEDIA_NOT_ATTACHABLE);
		}
	}

	// 반려된 운영자는 다시 신청할 수 있다
	private void validateReceivable(OperatorReviewIntakeRequest request, String operatorUuid) {
		// [임의] 이미 승인된 운영자는 다시 신청하지 않는다 (사업자 정보 변경은 이번 범위 밖, TD-07 A)
		if (approvalRequestRepository.existsByOperatorUuidAndStatus(operatorUuid, ApprovalStatus.APPROVED)) {
			throw new BusinessException(TempleErrorCode.OPERATOR_ALREADY_APPROVED);
		}
		// [임의] 같은 번호로 이미 승인된 사업자가 있으면 막는다
		if (approvalRequestRepository.existsByRegistrationTypeAndRegistrationNumberAndStatus(
			request.registrationType(), request.registrationNumber(), ApprovalStatus.APPROVED)) {
			throw new BusinessException(TempleErrorCode.BUSINESS_ALREADY_APPROVED);
		}
	}
}
