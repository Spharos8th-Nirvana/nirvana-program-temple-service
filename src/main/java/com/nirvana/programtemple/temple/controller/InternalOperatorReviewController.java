package com.nirvana.programtemple.temple.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nirvana.internalauth.PublicAccess;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.temple.dto.request.OperatorReviewIntakeRequest;
import com.nirvana.programtemple.temple.dto.response.OperatorReviewIntakeResponse;
import com.nirvana.programtemple.temple.service.BusinessApprovalCommandService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

// 서비스 간 호출: Auth 의 운영자 가입 신청을 사업자 심사 대상으로 접수한다
// /internal/** 은 Gateway 가 라우팅하지 않고 필터도 인증하지 않는다 (결정 34)
@PublicAccess
@RestController
@RequestMapping("/internal/v1/operator-reviews")
@RequiredArgsConstructor
public class InternalOperatorReviewController {

	private final BusinessApprovalCommandService commandService;

	@PostMapping
	public ApiResponse<OperatorReviewIntakeResponse> receive(@Valid @RequestBody OperatorReviewIntakeRequest request) {
		return ApiResponse.success(commandService.receive(request));
	}
}
