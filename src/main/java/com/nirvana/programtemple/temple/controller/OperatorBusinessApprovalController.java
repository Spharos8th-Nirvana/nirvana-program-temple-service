package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.CurrentOperator;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.SubmitBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 사업자 승인 신청과 내 신청 상태 조회
@RestController
@RequestMapping("/api/v1/temples/approval-requests")
@RequiredArgsConstructor
public class OperatorBusinessApprovalController {

	private final BusinessApprovalCommandService commandService;
	private final BusinessApprovalQueryService queryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<BusinessApprovalResponse> submit(
		@CurrentOperator UUID operatorUuid,
		@Valid @RequestBody SubmitBusinessApprovalRequest request) {
		return ApiResponse.success(commandService.submit(request, operatorUuid));
	}

	@GetMapping("/me")
	public ApiResponse<BusinessApprovalResponse> getMyLatest(@CurrentOperator UUID operatorUuid) {
		return ApiResponse.success(queryService.getMyLatest(operatorUuid));
	}
}
