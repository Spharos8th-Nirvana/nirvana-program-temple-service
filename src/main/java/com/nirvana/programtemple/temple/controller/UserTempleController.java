package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.PublicAccess;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.service.TempleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 일반 사용자: 공개 상태(ACTIVE, INACTIVE) 사찰 조회
@PublicAccess
@RestController
@RequestMapping("/api/v1/temples")
@RequiredArgsConstructor
public class UserTempleController implements UserTempleApi {

	private final TempleQueryService templeQueryService;

	@GetMapping
	public ApiResponse<PageResponse<TempleSummaryResponse>> listTemples(
		@Valid @ModelAttribute TempleSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(templeQueryService.listPublicTemples(condition, pageQuery));
	}

	@GetMapping("/{templeUuid}")
	public ApiResponse<TempleDetailResponse> getTemple(@PathVariable UUID templeUuid) {
		return ApiResponse.success(templeQueryService.getPublicTemple(templeUuid));
	}
}
