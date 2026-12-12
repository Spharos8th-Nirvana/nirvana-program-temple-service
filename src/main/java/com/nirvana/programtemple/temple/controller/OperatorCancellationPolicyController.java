package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.AccountType;
import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.internalauth.LoginAccount;
import com.nirvana.internalauth.RequireAccountType;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.ReplaceCancellationPolicyRequest;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;
import com.nirvana.programtemple.temple.service.CancellationPolicyCommandService;
import com.nirvana.programtemple.temple.service.CancellationPolicyQueryService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 사찰 운영자: 취소·환불 정책 저장(새 버전)·조회 (#72)
@RequireAccountType(AccountType.OPERATOR)
@RestController
@RequestMapping("/api/v1/temples")
@RequiredArgsConstructor
public class OperatorCancellationPolicyController implements OperatorCancellationPolicyApi {

	private final CancellationPolicyCommandService commandService;
	private final CancellationPolicyQueryService queryService;

	@PutMapping("/{templeUuid}/cancellation-policy")
	public ApiResponse<CancellationPolicyResponse> replacePolicy(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid,
		@Valid @RequestBody ReplaceCancellationPolicyRequest request) {
		return ApiResponse.success(commandService.replacePolicy(templeUuid, request, operator.accountId()));
	}

	@GetMapping("/{templeUuid}/cancellation-policy")
	public ApiResponse<CancellationPolicyResponse> getPolicy(
		@LoginAccount CurrentAccount operator,
		@PathVariable UUID templeUuid) {
		return ApiResponse.success(queryService.getActivePolicy(templeUuid, operator.accountId()));
	}
}
