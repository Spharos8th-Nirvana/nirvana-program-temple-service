package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.AdminTempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.service.TempleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 상태의 사찰 조회
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. SUPER_ADMIN 같은 관리자 세부 역할은 아직 확인하지 않는다
// [미구현] 관리자 일시정지 API. 관리자는 INACTIVE 전환만 할 수 있고 기존 예약은 취소하지 않는다 (MEM-22)
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/temples")
@RequiredArgsConstructor
public class AdminTempleController {

	private final TempleQueryService templeQueryService;

	@GetMapping
	public ApiResponse<PageResponse<TempleSummaryResponse>> listTemples(
		@Valid @ModelAttribute AdminTempleSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(templeQueryService.listTemples(condition, pageQuery));
	}

	@GetMapping("/{templeUuid}")
	public ApiResponse<TempleDetailResponse> getTemple(@PathVariable UUID templeUuid) {
		return ApiResponse.success(templeQueryService.getTemple(templeUuid));
	}
}
