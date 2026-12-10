package com.nirvana.programtemple.temple.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.exception.ErrorCode;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.request.OperatorReviewIntakeRequest;
import com.nirvana.programtemple.temple.client.MediaAttachability;
import com.nirvana.programtemple.temple.client.MediaClient;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.dto.response.OperatorReviewIntakeResponse;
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
	private BusinessReviewEventRecorder reviewEventRecorder;

	@Mock
	private MediaClient mediaClient;

	@InjectMocks
	private BusinessApprovalCommandService commandService;

	@Test
	void receive_savesPendingRequest() {
		given(approvalRequestRepository.save(any(BusinessApprovalRequest.class)))
			.willAnswer(invocation -> invocation.getArgument(0));

		OperatorReviewIntakeResponse response = commandService.receive(intakeRequest("테스트 사찰"));

		assertThat(response.approvalRequestUuid()).isNotNull();
		verify(approvalRequestRepository).save(any(BusinessApprovalRequest.class));
	}

	@Test
	void receive_withCertificate_checksMediaWithOperatorAsOwner() {
		UUID mediaUuid = UUID.randomUUID();
		given(mediaClient.checkAttachable(OPERATOR_UUID, List.of(mediaUuid)))
			.willReturn(new MediaAttachability(true, List.of(new MediaAttachability.Item(mediaUuid, true, null))));
		given(approvalRequestRepository.save(any(BusinessApprovalRequest.class)))
			.willAnswer(invocation -> invocation.getArgument(0));

		commandService.receive(intakeRequestWithCertificate(mediaUuid));

		verify(approvalRequestRepository).save(any(BusinessApprovalRequest.class));
	}

	@Test
	void receive_withUnattachableCertificate_isRejected() {
		UUID mediaUuid = UUID.randomUUID();
		given(mediaClient.checkAttachable(OPERATOR_UUID, List.of(mediaUuid))).willReturn(new MediaAttachability(
			false, List.of(new MediaAttachability.Item(mediaUuid, false, "MEDIA_NOT_OWNED"))));

		assertErrorCode(() -> commandService.receive(intakeRequestWithCertificate(mediaUuid)),
			TempleErrorCode.CERTIFICATE_MEDIA_NOT_ATTACHABLE);
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void receive_whenMediaIsDown_isRejectedWithoutSaving() {
		UUID mediaUuid = UUID.randomUUID();
		given(mediaClient.checkAttachable(any(), any()))
			.willThrow(new BusinessException(TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE));

		assertErrorCode(() -> commandService.receive(intakeRequestWithCertificate(mediaUuid)),
			TempleErrorCode.MEDIA_SERVICE_UNAVAILABLE);
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void receive_withoutCertificate_doesNotCallMedia() {
		given(approvalRequestRepository.save(any(BusinessApprovalRequest.class)))
			.willAnswer(invocation -> invocation.getArgument(0));

		commandService.receive(intakeRequest("테스트 사찰"));

		verifyNoInteractions(mediaClient);
	}

	@Test
	void receive_samePendingApplication_returnsExistingRequestWithoutSaving() {
		BusinessApprovalRequest pending = intakeRequest("테스트 사찰").toEntity();
		given(approvalRequestRepository.findFirstByOperatorUuidAndStatusOrderByIdDesc(OPERATOR_UUID.toString(),
			ApprovalStatus.PENDING)).willReturn(Optional.of(pending));

		OperatorReviewIntakeResponse response = commandService.receive(intakeRequest("테스트 사찰"));

		assertThat(response.approvalRequestUuid()).hasToString(pending.getUuid());
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void receive_differentPendingApplication_isConflict() {
		BusinessApprovalRequest pending = intakeRequest("테스트 사찰").toEntity();
		given(approvalRequestRepository.findFirstByOperatorUuidAndStatusOrderByIdDesc(OPERATOR_UUID.toString(),
			ApprovalStatus.PENDING)).willReturn(Optional.of(pending));

		assertErrorCode(() -> commandService.receive(intakeRequest("다른 상호")),
			TempleErrorCode.APPROVAL_REQUEST_CONTENT_CONFLICT);
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void receive_blockedWhenOperatorAlreadyApproved() {
		given(approvalRequestRepository.existsByOperatorUuidAndStatus(OPERATOR_UUID.toString(),
			ApprovalStatus.APPROVED)).willReturn(true);

		assertErrorCode(() -> commandService.receive(intakeRequest("테스트 사찰")),
			TempleErrorCode.OPERATOR_ALREADY_APPROVED);
		verify(approvalRequestRepository, never()).save(any());
	}

	@Test
	void receive_blockedWhenNumberAlreadyApproved() {
		given(approvalRequestRepository.existsByRegistrationTypeAndRegistrationNumberAndStatus(
			RegistrationType.BUSINESS, "1234567890", ApprovalStatus.APPROVED)).willReturn(true);

		assertErrorCode(() -> commandService.receive(intakeRequest("테스트 사찰")),
			TempleErrorCode.BUSINESS_ALREADY_APPROVED);
	}

	@Test
	void approve_savesApprovedEvent() {
		BusinessApprovalRequest pending = intakeRequest("테스트 사찰").toEntity();
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.approve(REQUEST_UUID, ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.APPROVED);
		verify(reviewEventRecorder).recordApproved(pending);
		verify(reviewEventRecorder, never()).recordRejected(any());
	}

	@Test
	void reject_savesRejectedEvent() {
		BusinessApprovalRequest pending = intakeRequest("테스트 사찰").toEntity();
		given(approvalReader.getForReview(REQUEST_UUID)).willReturn(pending);

		BusinessApprovalResponse response = commandService.reject(REQUEST_UUID,
			new RejectBusinessApprovalRequest("증빙 불일치"), ADMIN_UUID);

		assertThat(response.status()).isEqualTo(ApprovalStatus.REJECTED);
		assertThat(response.rejectReason()).isEqualTo("증빙 불일치");
		verify(reviewEventRecorder).recordRejected(pending);
		verify(reviewEventRecorder, never()).recordApproved(any());
	}

	private static OperatorReviewIntakeRequest intakeRequestWithCertificate(UUID mediaUuid) {
		return new OperatorReviewIntakeRequest(OPERATOR_UUID, RegistrationType.BUSINESS, "1234567890", "테스트 사찰",
			"홍길동", LocalDate.of(2020, 1, 1), mediaUuid);
	}

	private static OperatorReviewIntakeRequest intakeRequest(String businessName) {
		return new OperatorReviewIntakeRequest(OPERATOR_UUID, RegistrationType.BUSINESS, "1234567890", businessName,
			"홍길동", LocalDate.of(2020, 1, 1), null);
	}

	private static void assertErrorCode(Runnable action, ErrorCode expected) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(expected);
	}
}
