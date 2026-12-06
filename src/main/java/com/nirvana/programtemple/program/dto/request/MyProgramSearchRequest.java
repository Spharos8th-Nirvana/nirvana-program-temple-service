package com.nirvana.programtemple.program.dto.request;

import java.util.Set;

import com.nirvana.programtemple.program.entity.ProgramStatus;

// 운영자 내 사찰 프로그램 목록 조건. 상태를 주지 않으면 모든 상태
public record MyProgramSearchRequest(
	ProgramStatus status
) {

	public Set<ProgramStatus> statuses() {
		return status == null ? ProgramStatus.ALL_STATUSES : Set.of(status);
	}
}
