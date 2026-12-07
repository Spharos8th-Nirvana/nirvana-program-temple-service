package com.nirvana.programtemple.program.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// 관리자 프로그램 운영 중지. 사유 필수 (와이어프레임 관리자 5. "조치 사유")
// [가정] 사유 최대 255자. DDL 길이 확인 필요
public record SuspendProgramRequest(
	@NotBlank @Size(max = 255) String reason
) {
}
