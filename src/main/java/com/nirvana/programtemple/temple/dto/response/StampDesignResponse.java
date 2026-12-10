package com.nirvana.programtemple.temple.dto.response;

import java.time.Instant;
import java.util.List;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.entity.StampDesign;
import com.nirvana.programtemple.temple.entity.StampDesignStatus;

// [미구현] 이미지 주소(CDN). media 연동 때 mediaUuid 로 만든다
public record StampDesignResponse(
	String stampDesignUuid,
	String templeUuid,
	int versionNo,
	StampDesignStatus status,
	String mediaUuid,
	String name,
	String description,
	String changeReason,
	Instant createdAt,
	Instant updatedAt
) {

	public static StampDesignResponse of(StampDesign design, String templeUuid) {
		return new StampDesignResponse(
			design.getUuid(),
			templeUuid,
			design.getVersionNo(),
			design.getStatus(),
			design.getMediaUuid(),
			design.getName(),
			design.getDescription(),
			design.getChangeReason(),
			UtcDateTimes.toInstant(design.getCreatedAt()),
			UtcDateTimes.toInstant(design.getUpdatedAt()));
	}

	public static List<StampDesignResponse> listOf(List<StampDesign> designs, String templeUuid) {
		return designs.stream().map(design -> of(design, templeUuid)).toList();
	}
}
