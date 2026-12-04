package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.service.ProgramScheduleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 모든 상태의 회차 조회
// [권한] 관리자(ADMIN, SUPER_ADMIN) 계정인지 아직 확인하지 않는다
@RestController
@RequestMapping("/api/v1/admin/programs/{programUuid}/schedules")
@RequiredArgsConstructor
public class AdminProgramScheduleController {

	private final ProgramScheduleQueryService scheduleQueryService;

	@GetMapping
	public ApiResponse<PageResponse<ProgramScheduleResponse>> listSchedules(
		@PathVariable UUID programUuid,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(scheduleQueryService.listSchedules(programUuid, pageQuery));
	}
}
