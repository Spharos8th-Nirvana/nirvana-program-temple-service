package com.nirvana.programtemple.passport.dto.response;

import java.time.Instant;
import java.util.UUID;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.passport.entity.UserPassport;

// 내 패스포트. 받은 스탬프 개수를 함께 준다
public record PassportResponse(UUID passportUuid, Instant createdAt, long stampCount) {

	public static PassportResponse of(UserPassport passport, long stampCount) {
		return new PassportResponse(UUID.fromString(passport.getUuid()),
			UtcDateTimes.toInstant(passport.getCreatedAt()), stampCount);
	}
}
