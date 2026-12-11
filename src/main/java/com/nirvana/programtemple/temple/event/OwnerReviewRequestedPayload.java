package com.nirvana.programtemple.temple.event;

import static com.nirvana.programtemple.temple.dto.request.BusinessApprovalInputLimits.BUSINESS_NAME_MAX;
import static com.nirvana.programtemple.temple.dto.request.BusinessApprovalInputLimits.REGISTRATION_NUMBER_PATTERN;
import static com.nirvana.programtemple.temple.dto.request.BusinessApprovalInputLimits.REPRESENTATIVE_NAME_MAX;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nirvana.programtemple.common.event.EventPayload;
import com.nirvana.programtemple.common.event.InvalidEventException;
import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

// Auth 가 운영자 가입 때 보내는 사업자 심사 접수 요청 (OwnerReviewRequested)의 payload
// 증빙 파일(1~5개)은 Media 가 확인을 끝낸 값이라 다시 확인하지 않는다
@JsonIgnoreProperties(ignoreUnknown = true)
public record OwnerReviewRequestedPayload(String applicationUuid, String operatorUuid, String registrationType,
	String registrationNumber, String businessName, String representativeName, String openingDate,
	List<String> fileUuids) implements EventPayload {

	public static final String EVENT_TYPE = "OwnerReviewRequested";
	static final int MAX_FILES = 5;

	@Override
	public void validate() {
		EventPayload.requireUuid(applicationUuid, "applicationUuid");
		EventPayload.requireUuid(operatorUuid, "operatorUuid");
		EventPayload.requireText(businessName, "businessName");
		EventPayload.requireText(representativeName, "representativeName");
		if (businessName.length() > BUSINESS_NAME_MAX || representativeName.length() > REPRESENTATIVE_NAME_MAX) {
			throw new InvalidEventException("Payload name is too long");
		}
		parseRegistrationType();
		if (registrationNumber == null || !registrationNumber.matches(REGISTRATION_NUMBER_PATTERN)) {
			throw new InvalidEventException("Payload registrationNumber is invalid");
		}
		parseOpeningDate();
		validateFiles();
	}

	// 접수 대기 신청으로 바꾼다. 대표 파일(certificateMediaUuid)은 첫 번째 파일이다 (관리자 화면 호환)
	public BusinessApprovalRequest toEntity() {
		return BusinessApprovalRequest.builder()
			.applicationUuid(applicationUuid)
			.operatorUuid(operatorUuid)
			.registrationType(parseRegistrationType())
			.registrationNumber(registrationNumber)
			.businessName(businessName)
			.representativeName(representativeName)
			.openingDate(parseOpeningDate())
			.certificateMediaUuid(fileUuids.get(0))
			.fileUuids(List.copyOf(fileUuids))
			.build();
	}

	private RegistrationType parseRegistrationType() {
		try {
			return RegistrationType.valueOf(registrationType);
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new InvalidEventException("Payload registrationType is invalid");
		}
	}

	private LocalDate parseOpeningDate() {
		try {
			return LocalDate.parse(openingDate);
		} catch (DateTimeParseException | NullPointerException e) {
			throw new InvalidEventException("Payload openingDate is invalid");
		}
	}

	private void validateFiles() {
		if (fileUuids == null || fileUuids.isEmpty() || fileUuids.size() > MAX_FILES) {
			throw new InvalidEventException("Payload fileUuids must have 1 to " + MAX_FILES + " files");
		}
		fileUuids.forEach(file -> EventPayload.requireUuid(file, "fileUuids"));
		if (fileUuids.stream().distinct().count() != fileUuids.size()) {
			throw new InvalidEventException("Payload fileUuids has duplicates");
		}
	}
}
