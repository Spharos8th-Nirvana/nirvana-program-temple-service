package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;

import java.util.Set;
import java.util.UUID;

import com.nirvana.programtemple.common.request.SearchKeywords;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

import jakarta.validation.constraints.Size;

// 관리자 프로그램 목록 조건 (와이어프레임 관리자 5. 프로그램 관리)
// ?templeUuid=...&status=SUSPENDED&category=TEMPLE_STAY&keyword=봉은&adminSuspended=true
// - keyword: 프로그램명 또는 사찰명 부분 일치
// - adminSuspended: 관리자 운영 중지 여부
public record AdminProgramSearchRequest(
	UUID templeUuid,
	ProgramStatus status,
	ProgramCategory category,
	@Size(max = KEYWORD_MAX) String keyword,
	Boolean adminSuspended
) {

	public String templeUuidText() {
		return templeUuid == null ? null : templeUuid.toString();
	}

	public Set<ProgramStatus> statuses() {
		return status == null ? ProgramStatus.ALL_STATUSES : Set.of(status);
	}

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}
}
