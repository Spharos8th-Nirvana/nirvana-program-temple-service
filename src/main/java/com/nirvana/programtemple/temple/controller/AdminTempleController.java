package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.AdminChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.AdminTempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;
import com.nirvana.programtemple.temple.service.TempleCommandService;
import com.nirvana.programtemple.temple.service.TempleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 상태의 사찰 조회
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. SUPER_ADMIN 같은 관리자 세부 역할은 아직 확인하지 않는다
// 관리자는 사찰을 INACTIVE 로만 바꿀 수 있고 기존 예약은 취소하지 않는다 (MEM-22)
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/temples")
@RequiredArgsConstructor
public class AdminTempleController implements AdminTempleApi {

	private final TempleQueryService templeQueryService;
	private final TempleCommandService templeCommandService;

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

	@PatchMapping("/{templeUuid}/status")
	public ApiResponse<TempleDetailResponse> changeTempleStatus(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody AdminChangeTempleStatusRequest request) {
		return ApiResponse.success(
			templeCommandService.changeTempleStatusByAdmin(templeUuid, request, admin.accountId()));
	}
}
