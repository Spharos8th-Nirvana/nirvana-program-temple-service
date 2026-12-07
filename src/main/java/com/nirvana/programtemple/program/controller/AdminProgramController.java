package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.AdminProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.SuspendProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.service.AdminProgramCommandService;
import com.nirvana.programtemple.program.service.ProgramQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 프로그램 조회, 운영 중지·재개 (와이어프레임 관리자 5. 프로그램 관리)
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. SUPER_ADMIN 같은 관리자 세부 역할은 아직 확인하지 않는다
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/programs")
@RequiredArgsConstructor
public class AdminProgramController {

	private final ProgramQueryService programQueryService;
	private final AdminProgramCommandService adminProgramCommandService;

	@GetMapping
	public ApiResponse<PageResponse<ProgramSummaryResponse>> listPrograms(
		@Valid @ModelAttribute AdminProgramSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(programQueryService.listPrograms(condition, pageQuery));
	}

	@GetMapping("/{programUuid}")
	public ApiResponse<ProgramManagementResponse> getProgram(@PathVariable UUID programUuid) {
		return ApiResponse.success(programQueryService.getProgram(programUuid));
	}

	// 운영 중지: 판매 목록·신규 예약에서 빠진다. 기존 예약은 유지. 사유 필수
	@PostMapping("/{programUuid}/suspend")
	public ApiResponse<ProgramManagementResponse> suspendProgram(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID programUuid,
		@Valid @RequestBody SuspendProgramRequest request) {
		return ApiResponse.success(adminProgramCommandService.suspend(programUuid, request, admin.accountId()));
	}

	@PostMapping("/{programUuid}/resume")
	public ApiResponse<ProgramManagementResponse> resumeProgram(@PathVariable UUID programUuid) {
		return ApiResponse.success(adminProgramCommandService.resume(programUuid));
	}
}
