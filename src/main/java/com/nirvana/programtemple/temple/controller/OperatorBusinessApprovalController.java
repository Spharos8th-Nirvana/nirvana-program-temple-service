package com.nirvana.programtemple.temple.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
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
import com.nirvana.programtemple.temple.dto.request.SubmitBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 사업자 승인 신청과 내 신청 상태 조회
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples/approval-requests")
@RequiredArgsConstructor
public class OperatorBusinessApprovalController {

	private final BusinessApprovalCommandService commandService;
	private final BusinessApprovalQueryService queryService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiResponse<BusinessApprovalResponse> submit(
		@LoginAccount CurrentAccount operator,
		@Valid @RequestBody SubmitBusinessApprovalRequest request) {
		return ApiResponse.success(commandService.submit(request, operator.accountId()));
	}

	@GetMapping("/me")
	public ApiResponse<BusinessApprovalResponse> getMyLatest(@LoginAccount CurrentAccount operator) {
		return ApiResponse.success(queryService.getMyLatest(operator.accountId()));
	}
}
