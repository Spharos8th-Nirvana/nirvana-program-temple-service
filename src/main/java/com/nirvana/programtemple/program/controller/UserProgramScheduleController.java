package com.nirvana.programtemple.program.controller;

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
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.service.ProgramScheduleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 일반 사용자: 판매 중인 회차 조회
@PublicAccess
@RestController
@RequestMapping("/api/v1/programs/{programUuid}/schedules")
@RequiredArgsConstructor
public class UserProgramScheduleController implements UserProgramScheduleApi {

	private final ProgramScheduleQueryService scheduleQueryService;

	@GetMapping
	public ApiResponse<PageResponse<ProgramScheduleResponse>> listSchedules(
		@PathVariable UUID programUuid,
		@Valid @ModelAttribute ScheduleSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(scheduleQueryService.listOnSaleSchedules(programUuid, condition, pageQuery));
	}
}
