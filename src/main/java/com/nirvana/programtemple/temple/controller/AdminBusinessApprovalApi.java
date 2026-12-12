package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.AdminBusinessApprovalSearchRequest;
import com.nirvana.programtemple.temple.dto.request.RejectBusinessApprovalRequest;
import com.nirvana.programtemple.temple.dto.response.BusinessApprovalResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// AdminBusinessApprovalController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "관리자 - 사업자 승인 심사", description = "접근 권한: ADMIN. 운영자 가입 때 접수된 사업자 승인 신청을 심사한다")
interface AdminBusinessApprovalApi {

	@Operation(summary = "승인 신청 목록 조회", description = "상태·접수일·검색어로 거른다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<PageResponse<BusinessApprovalResponse>> list(
		AdminBusinessApprovalSearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "승인 신청 상세 조회", description = "증빙 파일 UUID 목록(fileUuids)을 포함한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "APPROVAL_REQUEST_NOT_FOUND: 신청 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<BusinessApprovalResponse> get(
		UUID approvalRequestUuid);

	@Operation(summary = "승인", description = "대기 중인 신청을 승인하고 BusinessApproved 이벤트를 남긴다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "APPROVAL_REQUEST_NOT_FOUND: 신청 없음"),
		@ApiResponse(responseCode = "409", description = "APPROVAL_REQUEST_ALREADY_REVIEWED: 이미 처리된 신청")
	})
	com.nirvana.programtemple.common.response.ApiResponse<BusinessApprovalResponse> approve(
		CurrentAccount admin, UUID approvalRequestUuid);

	@Operation(summary = "반려", description = "대기 중인 신청을 반려 사유와 함께 반려한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "APPROVAL_REQUEST_NOT_FOUND: 신청 없음"),
		@ApiResponse(responseCode = "409", description = "APPROVAL_REQUEST_ALREADY_REVIEWED: 이미 처리된 신청")
	})
	com.nirvana.programtemple.common.response.ApiResponse<BusinessApprovalResponse> reject(
		CurrentAccount admin, UUID approvalRequestUuid, RejectBusinessApprovalRequest request);
}
