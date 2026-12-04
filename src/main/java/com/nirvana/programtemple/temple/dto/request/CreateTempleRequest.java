package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.*;

import java.math.BigDecimal;

import com.nirvana.programtemple.common.request.InputLimits;
import com.nirvana.programtemple.temple.entity.Temple;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 사업자 정보는 클라이언트가 보내지 않는다. 서버가 운영자의 승인 완료 신청을 찾아 넣는다 (12/03 결정)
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
	@Min(CAPACITY_MIN) Integer maxConcurrentCapacity
) {

	public Temple toEntity(String operatorUuid, String businessApprovalRequestUuid) {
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
			.businessApprovalRequestUuid(businessApprovalRequestUuid)
			.createdBy(operatorUuid)
			.build();
	}
}
