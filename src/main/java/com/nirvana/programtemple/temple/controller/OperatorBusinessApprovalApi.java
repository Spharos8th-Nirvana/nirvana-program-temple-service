package com.nirvana.programtemple.temple.controller;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// OperatorBusinessApprovalController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "운영자 - 사업자 승인", description = "접근 권한: OPERATOR(사찰 OWNER). 가입 때 접수된 내 사업자 승인 신청을 확인한다")
interface OperatorBusinessApprovalApi {

	@Operation(summary = "내 승인 신청 조회", description = "가장 최근 신청 1건과 처리 상태를 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "APPROVAL_REQUEST_NOT_FOUND: 신청 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<BusinessApprovalResponse> getMyLatest(
		CurrentAccount operator);
}
