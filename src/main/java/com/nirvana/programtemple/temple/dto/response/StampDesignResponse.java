package com.nirvana.programtemple.temple.dto.response;

import java.time.Instant;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.entity.StampDesign;

// [미구현] 이미지 주소(CDN). media 연동(#25) 때 mediaUuid 로 만든다
public record StampDesignResponse(
	String stampDesignUuid,
	String templeUuid,
	int versionNo,
	String mediaUuid,
	String name,
	String description,
	Instant createdAt
) {

	public static StampDesignResponse of(StampDesign design, String templeUuid) {
		return new StampDesignResponse(
			design.getUuid(),
			templeUuid,
			design.getVersionNo(),
			design.getMediaUuid(),
			design.getName(),
			design.getDescription(),
			UtcDateTimes.toInstant(design.getCreatedAt()));
	}
}
