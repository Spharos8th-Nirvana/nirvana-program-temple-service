package com.nirvana.programtemple.temple.dto.request;

import com.nirvana.programtemple.temple.entity.TempleStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 플랫폼 관리자의 사찰 상태 변경. 사유는 필수다 (운영 조치의 근거, 운영자 알림 문구)
public record AdminChangeTempleStatusRequest(
	@NotNull TempleStatus status,
	@NotBlank @Size(max = TempleInputLimits.STATUS_REASON_MAX) String reason
) {
}
