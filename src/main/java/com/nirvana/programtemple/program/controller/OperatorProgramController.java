package com.nirvana.programtemple.program.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;
import com.nirvana.programtemple.program.service.ProgramCommandService;
import com.nirvana.programtemple.program.service.ProgramTimetableCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 프로그램 등록·수정·상태 변경·삭제, 일정표 교체
// [미구현] 운영자가 자기 사찰의 프로그램을 판매 상태와 상관없이 조회하는 API. 권한 연결 때 함께 만든다 (12/02 결정)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/programs")
@RequiredArgsConstructor
public class OperatorProgramController {

	private final ProgramCommandService programCommandService;
	private final ProgramTimetableCommandService timetableCommandService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ProgramManagementResponse> createProgram(
		@LoginAccount CurrentAccount operator,
		@Valid @RequestBody CreateProgramRequest request) {
		return ApiResponse.success(programCommandService.createProgram(request, operator.accountId()));
	}

	@PatchMapping("/{programUuid}")
	public ApiResponse<ProgramManagementResponse> updateProgram(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody UpdateProgramRequest request) {
		return ApiResponse.success(programCommandService.updateProgram(programUuid, request, operator.accountId()));
	}

	@PatchMapping("/{programUuid}/status")
	public ApiResponse<ProgramManagementResponse> changeProgramStatus(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody ChangeProgramStatusRequest request) {
		return ApiResponse.success(programCommandService.changeProgramStatus(programUuid, request, operator.accountId()));
	}

	@DeleteMapping("/{programUuid}")
	public ResponseEntity<Void> deleteProgram(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid) {
		programCommandService.deleteProgram(programUuid, operator.accountId());
		return ResponseEntity.noContent().build();
	}

	// 일정표 통째 교체. 빈 배열이면 비운다 (#40)
	@PutMapping("/{programUuid}/timetables")
	public ApiResponse<List<ProgramTimetableResponse>> replaceTimetables(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody ReplaceProgramTimetablesRequest request) {
		return ApiResponse.success(
			timetableCommandService.replaceTimetables(programUuid, request, operator.accountId()));
	}
}
