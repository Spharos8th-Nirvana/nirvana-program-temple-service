package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.PublicAccess;
import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.program.dto.request.ProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramDetailResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.service.ProgramQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 일반 사용자: 판매 중인 프로그램 조회
@PublicAccess
@RestController
@RequestMapping("/api/v1/programs")
@RequiredArgsConstructor
public class UserProgramController implements UserProgramApi {

	private final ProgramQueryService programQueryService;

	@GetMapping
	public ApiResponse<CursorResponse<ProgramSummaryResponse>> listPrograms(
		@Valid @ModelAttribute ProgramSearchRequest condition,
		@Valid @ModelAttribute CursorQuery cursorQuery) {
		return ApiResponse.success(programQueryService.listOnSalePrograms(condition, cursorQuery));
	}

	@GetMapping("/{programUuid}")
	public ApiResponse<ProgramDetailResponse> getProgram(@PathVariable UUID programUuid) {
		return ApiResponse.success(programQueryService.getOnSaleProgram(programUuid));
	}
}
