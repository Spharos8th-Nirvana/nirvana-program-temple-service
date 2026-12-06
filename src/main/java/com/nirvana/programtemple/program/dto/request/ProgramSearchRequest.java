package com.nirvana.programtemple.program.dto.request;

import java.util.UUID;

import com.nirvana.programtemple.program.entity.ProgramCategory;

// 일반 사용자 프로그램 목록 조건. ?templeUuid=...&category=DAY
public record ProgramSearchRequest(
	UUID templeUuid,
	ProgramCategory category
) {

	public String templeUuidText() {
		return templeUuid == null ? null : templeUuid.toString();
	}
}
