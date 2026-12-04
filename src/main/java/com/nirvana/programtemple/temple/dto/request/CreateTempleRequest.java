package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.*;

import java.math.BigDecimal;
import java.util.UUID;

import com.nirvana.programtemple.common.request.InputLimits;
import com.nirvana.programtemple.temple.entity.Temple;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTempleRequest(
	@NotBlank @Size(max = NAME_MAX) String name,
	@NotBlank @Size(max = REGION_MAX) String region,
	@NotBlank @Size(max = POSTAL_CODE_MAX) String postalCode,
	@NotBlank @Size(max = ADDRESS_MAX) String address,
	@Size(max = ADDRESS_DETAIL_MAX) String addressDetail,
	@DecimalMin(LATITUDE_MIN) @DecimalMax(LATITUDE_MAX)
	@Digits(integer = COORDINATE_INTEGER_DIGITS, fraction = COORDINATE_FRACTION_DIGITS) BigDecimal latitude,
	@DecimalMin(LONGITUDE_MIN) @DecimalMax(LONGITUDE_MAX)
	@Digits(integer = COORDINATE_INTEGER_DIGITS, fraction = COORDINATE_FRACTION_DIGITS) BigDecimal longitude,
	@NotBlank @Size(max = CONTACT_NUMBER_MAX) String contactNumber,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String introduction,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String facilities,
	@Min(CAPACITY_MIN) Integer maxConcurrentCapacity,
	// [논의 필요] 사업자 UUID 를 클라이언트가 보낸다. 남의 검증 UUID 를 넣어도 막지 못하므로,
	// 가입·심사 흐름이 정해지면 서버가 운영자 UUID 로 찾아 넣도록 바꿔야 한다 (채연님, 진행 중)
	UUID businessVerificationUuid,
	UUID businessApprovalRequestUuid
) {

	// DDL CK_temples_business_source: 사업자 검증·승인 신청 중 정확히 하나만 있어야 한다
	@AssertTrue(message = "사업자 검증 또는 승인 신청 중 하나만 입력해야 합니다.")
	public boolean isSingleBusinessSource() {
		return (businessVerificationUuid == null) != (businessApprovalRequestUuid == null);
	}

	public String businessSourceUuid() {
		UUID source = businessVerificationUuid != null ? businessVerificationUuid : businessApprovalRequestUuid;
		return source.toString();
	}

	public Temple toEntity(String operatorUuid) {
		return Temple.builder()
			.name(name)
			.region(region)
			.postalCode(postalCode)
			.address(address)
			.addressDetail(addressDetail)
			.latitude(latitude)
			.longitude(longitude)
			.contactNumber(contactNumber)
			.introduction(introduction)
			.facilities(facilities)
			.maxConcurrentCapacity(maxConcurrentCapacity)
			.businessVerificationUuid(toText(businessVerificationUuid))
			.businessApprovalRequestUuid(toText(businessApprovalRequestUuid))
			.createdBy(operatorUuid)
			.build();
	}

	private static String toText(UUID uuid) {
		return uuid == null ? null : uuid.toString();
	}
}
