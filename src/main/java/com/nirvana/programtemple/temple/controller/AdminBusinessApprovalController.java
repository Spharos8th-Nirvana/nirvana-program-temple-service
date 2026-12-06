package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.programtemple.common.auth.CurrentOperator;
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
// [권한] 관리자 UUID 도 X-User-Id 헤더(@CurrentOperator)로 받는다. 관리자 계정인지는 아직 확인하지 않는다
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
		@CurrentOperator UUID adminUuid,
		@PathVariable UUID approvalRequestUuid) {
		return ApiResponse.success(commandService.approve(approvalRequestUuid, adminUuid));
	}

	@PostMapping("/{approvalRequestUuid}/reject")
	public ApiResponse<BusinessApprovalResponse> reject(
		@CurrentOperator UUID adminUuid,
		@PathVariable UUID approvalRequestUuid,
		@Valid @RequestBody RejectBusinessApprovalRequest request) {
		return ApiResponse.success(commandService.reject(approvalRequestUuid, request, adminUuid));
	}
}
