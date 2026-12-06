package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.common.request.InputLimits.NOT_BLANK_PATTERN;
import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.*;

import java.math.BigDecimal;

import com.nirvana.programtemple.common.request.InputLimits;
import com.nirvana.programtemple.temple.entity.TempleInfoChange;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// PATCH: 보내지 않은(null) 항목은 바꾸지 않는다
// 사찰의 선택 항목(상세 주소, 좌표, 소개 등)은 비우기를 지원하지 않는다 (12/02 결정)
public record UpdateTempleRequest(
	@Size(max = NAME_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String name,
	@Size(max = REGION_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String region,
	@Size(max = POSTAL_CODE_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String postalCode,
	@Size(max = ADDRESS_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String address,
	@Size(max = ADDRESS_DETAIL_MAX) String addressDetail,
	@DecimalMin(LATITUDE_MIN) @DecimalMax(LATITUDE_MAX)
	@Digits(integer = COORDINATE_INTEGER_DIGITS, fraction = COORDINATE_FRACTION_DIGITS) BigDecimal latitude,
	@DecimalMin(LONGITUDE_MIN) @DecimalMax(LONGITUDE_MAX)
	@Digits(integer = COORDINATE_INTEGER_DIGITS, fraction = COORDINATE_FRACTION_DIGITS) BigDecimal longitude,
	@Size(max = CONTACT_NUMBER_MAX) @Pattern(regexp = NOT_BLANK_PATTERN) String contactNumber,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String introduction,
	@Size(max = InputLimits.TEXT_MAX_LENGTH) String facilities,
	@Min(CAPACITY_MIN) Integer maxConcurrentCapacity
) {

	public TempleInfoChange toChange() {
		return new TempleInfoChange(name, region, postalCode, address, addressDetail, latitude, longitude,
			contactNumber, introduction, facilities, maxConcurrentCapacity);
	}
}
