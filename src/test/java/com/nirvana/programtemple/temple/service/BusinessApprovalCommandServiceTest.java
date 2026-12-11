package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.entity.ApprovalStatus;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;
import com.nirvana.programtemple.temple.event.OwnerReviewRequestedPayload;
import com.nirvana.programtemple.temple.repository.BusinessApprovalRequestRepository;

@ExtendWith(MockitoExtension.class)
class BusinessApprovalCommandServiceTest {

	private static final UUID OPERATOR_UUID = UUID.randomUUID();
	private static final UUID ADMIN_UUID = UUID.randomUUID();
	private static final UUID REQUEST_UUID = UUID.randomUUID();
	private static final UUID APPLICATION_UUID = UUID.randomUUID();
	private static final UUID FILE_UUID = UUID.randomUUID();
	private static final UUID FILE_UUID_2 = UUID.randomUUID();

	@Mock
	private BusinessApprovalRequestRepository approvalRequestRepository;

	@Mock
	private BusinessApprovalReader approvalReader;

	@Mock
	private BusinessReviewEventRecorder reviewEventRecorder;

	@InjectMocks
	private BusinessApprovalCommandService commandService;

	@Test
	void receive_savesPendingRequestAndRecordsSubmitted() {
		given(approvalRequestRepository.save(any(BusinessApprovalRequest.class)))
			.willAnswer(invocation -> invocation.getArgument(0));

		commandService.receive(payload("테스트 사찰"));

		ArgumentCaptor<BusinessApprovalRequest> captor = ArgumentCaptor.forClass(BusinessApprovalRequest.class);
		verify(approvalRequestRepository).save(captor.capture());
		BusinessApprovalRequest saved = captor.getValue();
		assertThat(saved.getStatus()).isEqualTo(ApprovalStatus.PENDING);
		assertThat(saved.getApplicationUuid()).isEqualTo(APPLICATION_UUID.toString());
		assertThat(saved.getFileUuids()).containsExactly(FILE_UUID.toString(), FILE_UUID_2.toString());
		assertThat(saved.getCertificateMediaUuid()).isEqualTo(FILE_UUID.toString());
		verify(reviewEventRecorder).recordSubmitted(saved);
		verify(reviewEventRecorder, never()).recordSubmissionFailed(any(), any(), any());
	}

	@Test
	void receive_sameApplicationAgain_recordsSubmittedForExistingWithoutSaving() {
		BusinessApprovalRequest existing = payload("테스트 사찰").toEntity();
		given(approvalRequestRepository.findByApplicationUuid(APPLICATION_UUID.toString()))
			.willReturn(Optional.of(existing));

		commandService.receive(payload("테스트 사찰"));

		verify(approvalRequestRepository, never()).save(any());
		verify(reviewEventRecorder).recordSubmitted(existing);
	}

	@Test
	void receive_whenOperatorAlreadyApproved_recordsFailedWithoutSaving() {
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.APPROVED)).willReturn(true);

		commandService.receive(payload("테스트 사찰"));

		assertFailedOnly("OPERATOR_ALREADY_APPROVED");
	}

	@Test
	void receive_whenNumberAlreadyApproved_recordsFailedWithoutSaving() {
		given(approvalRequestRepository.existsByRegistrationTypeAndRegistrationNumberAndStatus(
			RegistrationType.BUSINESS, "1234567890", ApprovalStatus.APPROVED)).willReturn(true);

		commandService.receive(payload("테스트 사찰"));

		assertFailedOnly("BUSINESS_ALREADY_APPROVED");
	}

	@Test
	void receive_whenAnotherApplicationIsPending_recordsFailedWithoutSaving() {
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.APPROVED)).willReturn(false);
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.PENDING)).willReturn(true);

		commandService.receive(payload("테스트 사찰"));

		assertFailedOnly("APPROVAL_REQUEST_ALREADY_PENDING");
	}

	private void assertFailedOnly(String reasonCode) {
		verify(approvalRequestRepository, never()).save(any());
		verify(reviewEventRecorder).recordSubmissionFailed(APPLICATION_UUID.toString(), OPERATOR_UUID.toString(),
			reasonCode);
		verify(reviewEventRecorder, never()).recordSubmitted(any());
	}

	@Test
	void approve_savesApprovedEvent() {
		BusinessApprovalRequest pending = payload("테스트 사찰").toEntity();
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.approve(REQUEST_UUID, ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.APPROVED);
		verify(reviewEventRecorder).recordApproved(pending);
		verify(reviewEventRecorder, never()).recordRejected(any());
	}

	@Test
	void reject_savesRejectedEvent() {
		BusinessApprovalRequest pending = payload("테스트 사찰").toEntity();
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.reject(REQUEST_UUID,
			new RejectBusinessApprovalRequest("증빙 불일치"), ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.REJECTED);
		assertThat(response.rejectReason()).isEqualTo("증빙 불일치");
		verify(reviewEventRecorder).recordRejected(pending);
		verify(reviewEventRecorder, never()).recordApproved(any());
	}

	private static OwnerReviewRequestedPayload payload(String businessName) {
		return new OwnerReviewRequestedPayload(APPLICATION_UUID.toString(), OPERATOR_UUID.toString(), "BUSINESS",
			"1234567890", businessName, "홍길동", "2020-01-01",
			List.of(FILE_UUID.toString(), FILE_UUID_2.toString()));
	}
}
