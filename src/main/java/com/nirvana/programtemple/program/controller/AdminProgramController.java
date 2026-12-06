package com.nirvana.programtemple.program.controller;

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
import com.nirvana.programtemple.program.dto.request.AdminProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.service.ProgramQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 프로그램 조회
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. SUPER_ADMIN 같은 관리자 세부 역할은 아직 확인하지 않는다
// [미구현] 관리자 강제 중지·해제 API
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/programs")
@RequiredArgsConstructor
public class AdminProgramController {

	private final ProgramQueryService programQueryService;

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
}
