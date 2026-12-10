package com.nirvana.programtemple.temple.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;

public record TempleDetailResponse(
	String templeUuid,
	String name,
	String region,
	String postalCode,
	String address,
	String addressDetail,
	BigDecimal latitude,
	BigDecimal longitude,
	String contactNumber,
	String introduction,
	String facilities,
	TempleStatus status,
	Integer maxConcurrentCapacity,
	Instant createdAt,
	Instant updatedAt,
	List<TempleImageResponse> images
) {

	public static TempleDetailResponse from(Temple temple, List<TempleImageResponse> images) {
		return new TempleDetailResponse(
			temple.getUuid(),
			temple.getName(),
			temple.getRegion(),
			temple.getPostalCode(),
			temple.getAddress(),
			temple.getAddressDetail(),
			temple.getLatitude(),
			temple.getLongitude(),
			temple.getContactNumber(),
			temple.getIntroduction(),
			temple.getFacilities(),
			temple.getStatus(),
			temple.getMaxConcurrentCapacity(),
			UtcDateTimes.toInstant(temple.getCreatedAt()),
			UtcDateTimes.toInstant(temple.getUpdatedAt()),
			images);
	}
}
