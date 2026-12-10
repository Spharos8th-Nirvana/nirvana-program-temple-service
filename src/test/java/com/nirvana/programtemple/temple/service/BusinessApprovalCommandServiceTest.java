package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.client.OperatorAccountClient;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.request.SubmitBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

@ExtendWith(MockitoExtension.class)
class BusinessApprovalCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID ADMIN_UUID = UUID.randomUUID();
	private static final UUID REQUEST_UUID = UUID.randomUUID();

	@Mock
	private BusinessApprovalRequestRepository approvalRequestRepository;

	@Mock
	private BusinessApprovalReader approvalReader;

	@Mock
	private OperatorAccountClient operatorAccountClient;

	@Mock
	private BusinessReviewEventRecorder reviewEventRecorder;

	@InjectMocks
	private BusinessApprovalCommandService commandService;

	@Test
	void submit_savesPendingRequest() {
		given(approvalRequestRepository.save(any(BusinessApprovalRequest.class)))
			.willAnswer(invocation -> invocation.getArgument(0));

		BusinessApprovalResponse response = commandService.submit(submitRequest(), OPERATOR_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.PENDING);
		assertThat(response.operatorUuid()).isEqualTo(OPERATOR_UUID.toString());
	}

	@Test
	void submit_blockedWhilePending() {
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.PENDING)).willReturn(true);

		assertErrorCode(() -> commandService.submit(submitRequest(), OPERATOR_UUID),
			TempleErrorCode.APPROVAL_REQUEST_ALREADY_PENDING);
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void submit_blockedWhenOperatorAlreadyApproved() {
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.PENDING)).willReturn(false);
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.APPROVED)).willReturn(true);

		assertErrorCode(() -> commandService.submit(submitRequest(), OPERATOR_UUID),
			TempleErrorCode.OPERATOR_ALREADY_APPROVED);
	}

	@Test
	void submit_blockedWhenNumberAlreadyApproved() {
		given(approvalRequestRepository.existsByRegistrationTypeAndRegistrationNumberAndStatus(
			RegistrationType.BUSINESS, "1234567890", ApprovalStatus.APPROVED)).willReturn(true);

		assertErrorCode(() -> commandService.submit(submitRequest(), OPERATOR_UUID),
			TempleErrorCode.BUSINESS_ALREADY_APPROVED);
	}

	@Test
	void approve_activatesOperatorAccount() {
		BusinessApprovalRequest pending = submitRequest().toEntity(OPERATOR_UUID.toString());
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.approve(REQUEST_UUID, ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.APPROVED);
		verify(operatorAccountClient).activateApprovedOperator(OPERATOR_UUID);
		verify(reviewEventRecorder).recordApproved(pending);
		verify(reviewEventRecorder, never()).recordRejected(any());
	}

	@Test
	void reject_doesNotActivateOperatorAccount() {
		BusinessApprovalRequest pending = submitRequest().toEntity(OPERATOR_UUID.toString());
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.reject(REQUEST_UUID,
			new RejectBusinessApprovalRequest("증빙 불일치"), ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.REJECTED);
		assertThat(response.rejectReason()).isEqualTo("증빙 불일치");
		verify(operatorAccountClient, never()).activateApprovedOperator(any());
		verify(reviewEventRecorder).recordRejected(pending);
		verify(reviewEventRecorder, never()).recordApproved(any());
	}

	private static SubmitBusinessApprovalRequest submitRequest() {
		return new SubmitBusinessApprovalRequest(RegistrationType.BUSINESS, "1234567890", "테스트 사찰", "홍길동",
			LocalDate.of(2020, 1, 1), null);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
