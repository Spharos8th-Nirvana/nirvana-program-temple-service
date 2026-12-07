package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramScheduleStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.CreateRecurringSchedulesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.RecurringSchedulesResponse;
import com.nirvana.programtemple.program.service.ProgramScheduleCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 회차 등록·수정·상태 변경·삭제
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/programs/{programUuid}/schedules")
@RequiredArgsConstructor
public class OperatorProgramScheduleController {

	private final ProgramScheduleCommandService scheduleCommandService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ProgramScheduleResponse> createSchedule(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody CreateProgramScheduleRequest request) {
		return ApiResponse.success(scheduleCommandService.createSchedule(programUuid, request, operator.accountId()));
	}

	// 반복 등록: 첫 회차 기준으로 repeatUntil 까지 고른 요일마다 만든다 (와이어프레임 Op4)
	@PostMapping("/recurring")
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<RecurringSchedulesResponse> createRecurringSchedules(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody CreateRecurringSchedulesRequest request) {
		return ApiResponse.success(
			scheduleCommandService.createRecurringSchedules(programUuid, request, operator.accountId()));
	}

	@PatchMapping("/{scheduleUuid}")
	public ApiResponse<ProgramScheduleResponse> updateSchedule(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@PathVariable UUID scheduleUuid,
		@Valid @RequestBody UpdateProgramScheduleRequest request) {
		return ApiResponse.success(
			scheduleCommandService.updateSchedule(programUuid, scheduleUuid, request, operator.accountId()));
	}

	@PatchMapping("/{scheduleUuid}/status")
	public ApiResponse<ProgramScheduleResponse> changeScheduleStatus(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@PathVariable UUID scheduleUuid,
		@Valid @RequestBody ChangeProgramScheduleStatusRequest request) {
		return ApiResponse.success(
			scheduleCommandService.changeScheduleStatus(programUuid, scheduleUuid, request, operator.accountId()));
	}

	@DeleteMapping("/{scheduleUuid}")
	public ResponseEntity<Void> deleteSchedule(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@PathVariable UUID scheduleUuid) {
		scheduleCommandService.deleteSchedule(programUuid, scheduleUuid, operator.accountId());
		return ResponseEntity.noContent().build();
	}
}
