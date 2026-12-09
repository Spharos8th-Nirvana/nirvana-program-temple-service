package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.TempleMedia;
import com.nirvana.programtemple.temple.entity.TempleMediaUsage;

public record TempleImageResponse(
	String mediaUuid,
	TempleMediaUsage usageType,
	String mediaUrl,
	int sortOrder,
	boolean representative
) {

	public static TempleImageResponse from(TempleMedia media) {
		return new TempleImageResponse(
			media.getMediaUuid(),
			media.getUsageType(),
			media.getMediaUrl(),
			media.getSortOrder(),
			Boolean.TRUE.equals(media.getThumbnailed()));
	}
}
