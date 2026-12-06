package com.nirvana.programtemple.program.dto.request;

import java.util.Set;
import java.util.UUID;

import com.nirvana.programtemple.program.entity.ProgramStatus;

// 관리자 프로그램 목록 조건. ?templeUuid=...&status=SUSPENDED
public record AdminProgramSearchRequest(
	UUID templeUuid,
	ProgramStatus status
) {

	public String templeUuidText() {
		return templeUuid == null ? null : templeUuid.toString();
	}

	public Set<ProgramStatus> statuses() {
		return status == null ? ProgramStatus.ALL_STATUSES : Set.of(status);
	}
}
