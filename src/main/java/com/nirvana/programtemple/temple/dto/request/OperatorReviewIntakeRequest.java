package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.BusinessApprovalInputLimits.*;

import java.time.LocalDate;
import java.util.UUID;

import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Auth 가 운영자 가입 때 보내는 사업자 심사 신청 (POST /internal/v1/operator-reviews)
public record OperatorReviewIntakeRequest(
	@NotNull UUID operatorUuid,
	@NotNull RegistrationType registrationType,
	@NotNull @Pattern(regexp = REGISTRATION_NUMBER_PATTERN, message = "하이픈 없이 숫자 10자리로 입력해주세요.")
	String registrationNumber,
	@NotBlank @Size(max = BUSINESS_NAME_MAX) String businessName,
	@NotBlank @Size(max = REPRESENTATIVE_NAME_MAX) String representativeName,
	@NotNull @PastOrPresent(message = "개업일은 오늘 이전이어야 합니다.") LocalDate openingDate,
	// [미구현] Media 에서 증빙 업로드 완료와 신청자 연결을 확인하지 않는다. 지금은 UUID 만 저장한다
	UUID certificateMediaUuid
) {

	public BusinessApprovalRequest toEntity() {
		return BusinessApprovalRequest.builder()
			.operatorUuid(operatorUuid.toString())
			.registrationType(registrationType)
			.registrationNumber(registrationNumber)
			.businessName(businessName)
			.representativeName(representativeName)
			.openingDate(openingDate)
			.certificateMediaUuid(certificateMediaUuid == null ? null : certificateMediaUuid.toString())
			.build();
	}
}
