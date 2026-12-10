package com.nirvana.programtemple.temple.dto.response;

import java.math.BigDecimal;

import com.nirvana.programtemple.temple.entity.Temple;
import com.nirvana.programtemple.temple.entity.TempleStatus;

public record TempleSummaryResponse(
	String templeUuid,
	String name,
	String region,
	String address,
	// 지도·거리 표시용 좌표 (TEM-Q-004). 입력하지 않은 사찰은 null
	BigDecimal latitude,
	BigDecimal longitude,
	String contactNumber,
	TempleStatus status,
	// 대표 이미지 주소. 대표가 없으면 null (#25)
	String thumbnailUrl
) {

	public static TempleSummaryResponse from(Temple temple, String thumbnailUrl) {
		return new TempleSummaryResponse(
			temple.getUuid(),
			temple.getName(),
			temple.getRegion(),
			temple.getAddress(),
			temple.getLatitude(),
			temple.getLongitude(),
			temple.getContactNumber(),
			temple.getStatus(),
			thumbnailUrl);
	}
}
