package com.nirvana.programtemple.temple.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

class BusinessApprovalRequestTest {

	private static final String ADMIN_UUID = "00000000-0000-0000-0000-000000000001";

	@Test
	void newRequest_isPendingAndMarkedManualOnly() {
		BusinessApprovalRequest request = newRequest();

		assertThat(request.getStatus()).isEqualTo(ApprovalStatus.PENDING);
		assertThat(request.getApiFailureType()).isEqualTo(ApiFailureType.UNSUPPORTED);
		assertThat(request.getUuid()).isNotNull();
	}

	@Test
	void approve_recordsReviewer() {
		BusinessApprovalRequest request = newRequest();

		request.approve(ADMIN_UUID);

		assertThat(request.getStatus()).isEqualTo(ApprovalStatus.APPROVED);
		assertThat(request.getReviewerUuid()).isEqualTo(ADMIN_UUID);
		assertThat(request.getReviewedAt()).isNotNull();
	}

	@Test
	void reject_keepsReason() {
		BusinessApprovalRequest request = newRequest();

		request.reject(ADMIN_UUID, "증빙 불일치");

		assertThat(request.getStatus()).isEqualTo(ApprovalStatus.REJECTED);
		assertThat(request.getRejectReason()).isEqualTo("증빙 불일치");
	}

	@Test
	void reviewedRequest_cannotBeReviewedAgain() {
		BusinessApprovalRequest request = newRequest();
		request.reject(ADMIN_UUID, "증빙 불일치");

		assertThatThrownBy(() -> request.approve(ADMIN_UUID))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(TempleErrorCode.APPROVAL_REQUEST_ALREADY_REVIEWED);
	}

	static BusinessApprovalRequest newRequest() {
		return BusinessApprovalRequest.builder()
			.operatorUuid("00000000-0000-0000-0000-000000000002")
			.registrationType(RegistrationType.BUSINESS)
			.registrationNumber("1234567890")
			.businessName("테스트 사찰")
			.representativeName("홍길동")
			.openingDate(LocalDate.of(2020, 1, 1))
			.build();
	}
}
