package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.temple.dto.request.ReplaceCancellationPolicyRequest;
import com.nirvana.programtemple.temple.dto.response.CancellationPolicyResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// OperatorCancellationPolicyController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "운영자 - 취소·환불 정책", description = "접근 권한: OPERATOR(사찰 OWNER). 사찰의 취소·환불 정책을 저장하고 조회한다")
interface OperatorCancellationPolicyApi {

	@Operation(summary = "정책 저장", description = "새 버전으로 저장하고 이전 정책은 끈다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류, "
				+ "DUPLICATE_POLICY_DEADLINE: 같은 기한의 구간이 두 개"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<CancellationPolicyResponse> replacePolicy(
		CurrentAccount operator, UUID templeUuid, ReplaceCancellationPolicyRequest request);

	@Operation(summary = "활성 정책 조회", description = "지금 적용 중인 정책을 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404",
			description = "TEMPLE_NOT_FOUND: 사찰 없음, CANCELLATION_POLICY_NOT_FOUND: 등록된 "
				+ "정책 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<CancellationPolicyResponse> getPolicy(
		CurrentAccount operator, UUID templeUuid);
}
