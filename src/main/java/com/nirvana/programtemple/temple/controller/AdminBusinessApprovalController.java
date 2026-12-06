package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.AccountType;
import com.nirvana.programtemple.common.auth.CurrentAccount;
import com.nirvana.programtemple.common.auth.LoginAccount;
import com.nirvana.programtemple.common.auth.RequireAccountType;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.AdminBusinessApprovalSearchRequest;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;
import com.nirvana.programtemple.temple.service.BusinessApprovalQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 플랫폼 관리자: 사업자 승인 신청 심사 (TD-02 B)
@RequireAccountType(AccountType.ADMIN)
@RestController
@RequestMapping("/api/v1/admin/temples/approval-requests")
@RequiredArgsConstructor
public class AdminBusinessApprovalController {

	private final BusinessApprovalCommandService commandService;
	private final BusinessApprovalQueryService queryService;

	@GetMapping
	public ApiResponse<PageResponse<BusinessApprovalResponse>> list(
		@Valid @ModelAttribute AdminBusinessApprovalSearchRequest condition,
		@Valid @ModelAttribute PageQuery pageQuery) {
		return ApiResponse.success(queryService.list(condition, pageQuery));
	}

	@GetMapping("/{approvalRequestUuid}")
	public ApiResponse<BusinessApprovalResponse> get(@PathVariable UUID approvalRequestUuid) {
		return ApiResponse.success(queryService.get(approvalRequestUuid));
	}

	@PostMapping("/{approvalRequestUuid}/approve")
	public ApiResponse<BusinessApprovalResponse> approve(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID approvalRequestUuid) {
		return ApiResponse.success(commandService.approve(approvalRequestUuid, admin.accountId()));
	}

	@PostMapping("/{approvalRequestUuid}/reject")
	public ApiResponse<BusinessApprovalResponse> reject(
		@LoginAccount CurrentAccount admin,
		@PathVariable UUID approvalRequestUuid,
		@Valid @RequestBody RejectBusinessApprovalRequest request) {
		return ApiResponse.success(commandService.reject(approvalRequestUuid, request, admin.accountId()));
	}
}
