package com.nirvana.programtemple.temple.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

import lombok.RequiredArgsConstructor;

// 사찰 운영자: 내 사업자 승인 신청 상태 조회 (신청은 가입 때 Auth 가 접수한다, #70)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples/approval-requests")
@RequiredArgsConstructor
public class OperatorBusinessApprovalController implements OperatorBusinessApprovalApi {

	private final BusinessApprovalQueryService queryService;

	@GetMapping("/me")
	public ApiResponse<BusinessApprovalResponse> getMyLatest(@LoginAccount CurrentAccount operator) {
		return ApiResponse.success(queryService.getMyLatest(operator.accountId()));
	}
}
