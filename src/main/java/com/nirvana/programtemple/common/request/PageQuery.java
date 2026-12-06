package com.nirvana.programtemple.common.request;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

// 목록 API 공통 페이지 조건. ?page=0&size=20
public record PageQuery(
	@Min(0) Integer page,
	@Min(1) @Max(MAX_SIZE) Integer size
) {

	public static final int DEFAULT_PAGE = 0;
	// [논의 필요] 모든 목록의 기본 20건·최대 100건. 화면 시안 기준으로 맞춘다 (프론트)
	public static final int DEFAULT_SIZE = 20;
	public static final int MAX_SIZE = 100;

	public PageQuery {
		page = page == null ? DEFAULT_PAGE : page;
		size = size == null ? DEFAULT_SIZE : size;
	}

	public Pageable toPageable(Sort sort) {
		return PageRequest.of(page, size, sort);
	}
}
