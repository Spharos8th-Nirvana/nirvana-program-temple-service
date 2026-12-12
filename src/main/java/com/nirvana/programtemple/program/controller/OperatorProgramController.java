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

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramImageResponse;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;
import com.nirvana.programtemple.program.service.ProgramCommandService;
import com.nirvana.programtemple.program.service.ProgramImageCommandService;
import com.nirvana.programtemple.program.service.ProgramTimetableCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 프로그램 등록·수정·상태 변경·삭제, 일정표·이미지 교체
// 운영자 조회는 OperatorMyProgramController (#42)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/programs")
@RequiredArgsConstructor
public class OperatorProgramController implements OperatorProgramApi {

	private final ProgramCommandService programCommandService;
	private final ProgramTimetableCommandService timetableCommandService;
	private final ProgramImageCommandService imageCommandService;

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

	// 등록 요청: 임시 저장한 프로그램이 판매 가능한지 검사한다. 통과하면 204, 상태는 그대로 (#71)
	@PostMapping("/{programUuid}/submit")
	public ResponseEntity<Void> submitProgram(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid) {
		programCommandService.submitProgram(programUuid, operator.accountId());
		return ResponseEntity.noContent().build();
	}

	@DeleteMapping("/{programUuid}")
	public ResponseEntity<Void> deleteProgram(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid) {
		programCommandService.deleteProgram(programUuid, operator.accountId());
		return ResponseEntity.noContent().build();
	}

	// 이미지 통째 교체. 보낸 순서가 노출 순서. 판매 중이 아니면 빈 배열로 비울 수 있다 (#65)
	@PutMapping("/{programUuid}/images")
	public ApiResponse<List<ProgramImageResponse>> replaceImages(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID programUuid,
		@Valid @RequestBody ReplaceProgramImagesRequest request) {
		return ApiResponse.success(imageCommandService.replaceImages(programUuid, request, operator.accountId()));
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
