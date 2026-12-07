package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;

import java.util.Set;

import com.nirvana.programtemple.common.request.SearchKeywords;
import com.nirvana.programtemple.program.entity.ProgramStatus;

import jakarta.validation.constraints.Size;

// 운영자 내 사찰 프로그램 목록 조건. 상태를 주지 않으면 모든 상태
// keyword: 프로그램명 부분 일치 (PRG-10 "프로그램명 검색")
public record MyProgramSearchRequest(
	ProgramStatus status,
	@Size(max = KEYWORD_MAX) String keyword
) {

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}

	public Set<ProgramStatus> statuses() {
		return status == null ? ProgramStatus.ALL_STATUSES : Set.of(status);
	}
}
