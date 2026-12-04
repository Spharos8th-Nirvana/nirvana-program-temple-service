package com.nirvana.programtemple.temple.dto.request;

import static com.nirvana.programtemple.temple.dto.request.TempleInputLimits.REGION_MAX;

import jakarta.validation.constraints.Size;

// 일반 사용자 사찰 목록 조건. ?region=11&sort=NAME_ASC
public record TempleSearchRequest(
	@Size(max = REGION_MAX) String region,
	TempleSort sort
) {

	public TempleSearchRequest {
		sort = sort == null ? TempleSort.DEFAULT : sort;
	}
}
