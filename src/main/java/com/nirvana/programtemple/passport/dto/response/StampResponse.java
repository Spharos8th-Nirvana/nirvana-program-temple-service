package com.nirvana.programtemple.passport.dto.response;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.passport.entity.Stamp;

// 받은 스탬프 한 장. 이름·파일은 발급 당시 도안 그대로다
public record StampResponse(UUID stampUuid, UUID templeUuid, String templateName, UUID mediaUuid, Instant issuedAt) {

	public static StampResponse of(Stamp stamp) {
		return new StampResponse(UUID.fromString(stamp.getUuid()), UUID.fromString(stamp.getTempleUuid()),
			stamp.getTemplateName(), UUID.fromString(stamp.getMediaUuid()),
			UtcDateTimes.toInstant(stamp.getIssuedAt()));
	}

	public static List<StampResponse> listOf(List<Stamp> stamps) {
		return stamps.stream().map(StampResponse::of).toList();
	}
}
