package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.MyProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;
import com.nirvana.programtemple.program.service.ProgramQueryService;
import com.nirvana.programtemple.program.service.ProgramScheduleQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 내 사찰 프로그램·회차를 판매 상태와 상관없이 조회 (#42)
// 공개 조회(/api/v1/programs/{programUuid})와 겹치지 않게 내 사찰(me) 아래에 둔다 (컨벤션 07)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples/me/programs")
@RequiredArgsConstructor
public class OperatorMyProgramController {

	private final ProgramQueryService programQueryService;
	private final ProgramScheduleQueryService scheduleQueryService;

	@GetMapping
	public ApiResponse<PageResponse<ProgramSummaryResponse>> listMyPrograms(
		@LoginAccount CurrentAccount operator,
		@Valid @ModelAttribute MyProgramSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(programQueryService.listMyPrograms(operator.accountId(), condition, pageQuery));
	}

	@GetMapping("/{programUuid}")
	public ApiResponse<ProgramManagementResponse> getMyProgram(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid) {
		return ApiResponse.success(programQueryService.getMyProgram(operator.accountId(), programUuid));
	}

	@GetMapping("/{programUuid}/schedules")
	public ApiResponse<PageResponse<ProgramScheduleResponse>> listMySchedules(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @ModelAttribute ScheduleSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(
			scheduleQueryService.listMySchedules(operator.accountId(), programUuid, condition, pageQuery));
	}
}
