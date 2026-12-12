package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.service.ProgramScheduleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 상태의 회차 조회
// [권한] ADMIN 계정 유형은 @RequireAccountType 으로 확인한다. SUPER_ADMIN 같은 관리자 세부 역할은 아직 확인하지 않는다
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/programs/{programUuid}/schedules")
@RequiredArgsConstructor
public class AdminProgramScheduleController implements AdminProgramScheduleApi {

	private final ProgramScheduleQueryService scheduleQueryService;

	@GetMapping
	public ApiResponse<PageResponse<ProgramScheduleResponse>> listSchedules(
		@PathVariable UUID programUuid,
		@Valid @ModelAttribute ScheduleSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(scheduleQueryService.listSchedules(programUuid, condition, pageQuery));
	}
}
