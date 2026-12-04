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

// 운영자의 사업자 승인 신청
public record SubmitBusinessApprovalRequest(
	@NotNull RegistrationType registrationType,
	@NotNull @Pattern(regexp = REGISTRATION_NUMBER_PATTERN, message = "하이픈 없이 숫자 10자리로 입력해주세요.")
	String registrationNumber,
	@NotBlank @Size(max = BUSINESS_NAME_MAX) String businessName,
	@NotBlank @Size(max = REPRESENTATIVE_NAME_MAX) String representativeName,
	@NotNull @PastOrPresent(message = "개업일은 오늘 이전이어야 합니다.") LocalDate openingDate,
	// [논의 필요] 증빙 파일 보관 위치. 정책은 "비공개 파일은 도메인이 관리"인데 DDL 은 media UUID 다 (팀, #25 이미지 연결)
	UUID certificateMediaUuid
) {

	public BusinessApprovalRequest toEntity(String operatorUuid) {
		return BusinessApprovalRequest.builder()
			.operatorUuid(operatorUuid)
			.registrationType(registrationType)
			.registrationNumber(registrationNumber)
			.businessName(businessName)
			.representativeName(representativeName)
			.openingDate(openingDate)
			.certificateMediaUuid(certificateMediaUuid == null ? null : certificateMediaUuid.toString())
			.build();
	}
}
