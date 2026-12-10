package com.nirvana.programtemple.temple.dto.request;

import com.nirvana.programtemple.temple.entity.TempleStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangeTempleStatusRequest(
	@NotNull TempleStatus status,
	// 변경 사유(선택). 운영자 알림 문구에 쓴다 (통합본 19번)
	@Size(max = TempleInputLimits.STATUS_REASON_MAX) String reason
) {
}
