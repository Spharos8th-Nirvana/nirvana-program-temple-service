package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.common.request.SearchKeywords.KEYWORD_MAX;
import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.REGION_MAX;

import com.nirvana.programtemple.common.request.SearchKeywords;

import jakarta.validation.constraints.Size;

// 일반 사용자 사찰 목록 조건. ?region=11&keyword=봉은&sort=NAME_ASC
// keyword 는 사찰명 부분 일치 (TEM-Q-001, 와이어프레임 사찰 메인 "키워드 검색")
public record TempleSearchRequest(
	@Size(max = REGION_MAX) String region,
	@Size(max = KEYWORD_MAX) String keyword,
	TempleSort sort
) {

	public TempleSearchRequest {
		sort = sort == null ? TempleSort.DEFAULT : sort;
	}

	public String keywordPattern() {
		return SearchKeywords.containsPattern(keyword);
	}
}
