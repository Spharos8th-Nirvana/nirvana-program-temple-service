package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;

public record TempleSummaryResponse(
	String templeUuid,
	String name,
	String region,
	String address,
	String contactNumber,
	TempleStatus status
) {

	public static TempleSummaryResponse from(Temple temple) {
		return new TempleSummaryResponse(
			temple.getUuid(),
			temple.getName(),
			temple.getRegion(),
			temple.getAddress(),
			temple.getContactNumber(),
			temple.getStatus());
	}
}
