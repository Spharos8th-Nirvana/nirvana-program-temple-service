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

import com.nirvana.programtemple.common.auth.CurrentOperator;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.service.ProgramCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 프로그램 등록·수정·상태 변경·삭제
// [미구현] 운영자가 자기 사찰의 프로그램을 판매 상태와 상관없이 조회하는 API. 권한 연결 때 함께 만든다 (12/02 결정)
@RestController
@RequestMapping("/api/v1/programs")
@RequiredArgsConstructor
public class OperatorProgramController {

	private final ProgramCommandService programCommandService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<ProgramManagementResponse> createProgram(
		@CurrentOperator UUID operatorUuid,
		@Valid @RequestBody CreateProgramRequest request) {
		return ApiResponse.success(programCommandService.createProgram(request, operatorUuid));
	}

	@PatchMapping("/{programUuid}")
	public ApiResponse<ProgramManagementResponse> updateProgram(
		@CurrentOperator UUID operatorUuid,
		@PathVariable UUID programUuid,
		@Valid @RequestBody UpdateProgramRequest request) {
		return ApiResponse.success(programCommandService.updateProgram(programUuid, request, operatorUuid));
	}

	@PatchMapping("/{programUuid}/status")
	public ApiResponse<ProgramManagementResponse> changeProgramStatus(
		@CurrentOperator UUID operatorUuid,
		@PathVariable UUID programUuid,
		@Valid @RequestBody ChangeProgramStatusRequest request) {
		return ApiResponse.success(programCommandService.changeProgramStatus(programUuid, request, operatorUuid));
	}

	@DeleteMapping("/{programUuid}")
	public ResponseEntity<Void> deleteProgram(
		@CurrentOperator UUID operatorUuid,
		@PathVariable UUID programUuid) {
		programCommandService.deleteProgram(programUuid, operatorUuid);
		return ResponseEntity.noContent().build();
	}
}
