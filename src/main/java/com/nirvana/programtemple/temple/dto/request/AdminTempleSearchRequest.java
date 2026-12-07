package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;
import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.REGION_MAX;

import java.util.Set;

import com.nirvana.programtemple.common.request.SearchKeywords;
import com.nirvana.programtemple.temple.entity.TempleStatus;

import jakarta.validation.constraints.Size;

// 관리자 사찰 목록 조건. ?region=11&status=PREPARING&keyword=봉은
public record AdminTempleSearchRequest(
	@Size(max = REGION_MAX) String region,
	TempleStatus status,
	@Size(max = KEYWORD_MAX) String keyword
) {

	public Set<TempleStatus> statuses() {
		return status == null ? TempleStatus.ALL_STATUSES : Set.of(status);
	}

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}
}
