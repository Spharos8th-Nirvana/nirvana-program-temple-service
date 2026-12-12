package com.nirvana.programtemple.temple.controller;

import java.util.List;
import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.temple.dto.request.SaveStampDesignRequest;
import com.nirvana.programtemple.temple.dto.response.StampDesignResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// OperatorStampDesignController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "운영자 - 스탬프 도안", description = "접근 권한: OPERATOR(사찰 OWNER). 사찰 스탬프 도안의 초안 저장·수정·활성화·목록")
interface OperatorStampDesignApi {

	@Operation(summary = "도안 초안 저장", description = "새 초안을 만든다")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음"),
		@ApiResponse(responseCode = "409", description = "STAMP_DESIGN_MEDIA_ALREADY_USED: 이미 도안으로 쓰인 이미지")
	})
	com.nirvana.programtemple.common.response.ApiResponse<StampDesignResponse> saveDraft(
		CurrentAccount operator, UUID templeUuid, SaveStampDesignRequest request);

	@Operation(summary = "도안 초안 수정", description = "초안 상태의 도안만 수정한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404",
			description = "TEMPLE_NOT_FOUND: 사찰 없음, STAMP_DESIGN_NOT_FOUND: 도안 없음"),
		@ApiResponse(responseCode = "409",
			description = "STAMP_DESIGN_NOT_DRAFT: 초안이 아님, "
				+ "STAMP_DESIGN_MEDIA_ALREADY_USED: 이미 쓰인 이미지")
	})
	com.nirvana.programtemple.common.response.ApiResponse<StampDesignResponse> updateDraft(
		CurrentAccount operator, UUID templeUuid, UUID stampDesignUuid, SaveStampDesignRequest request);

	@Operation(summary = "도안 활성화", description = "초안을 활성화하고 이전 활성 도안은 끈다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404",
			description = "TEMPLE_NOT_FOUND: 사찰 없음, STAMP_DESIGN_NOT_FOUND: 도안 없음"),
		@ApiResponse(responseCode = "409", description = "STAMP_DESIGN_NOT_DRAFT: 초안이 아님")
	})
	com.nirvana.programtemple.common.response.ApiResponse<StampDesignResponse> activate(
		CurrentAccount operator, UUID templeUuid, UUID stampDesignUuid);

	@Operation(summary = "도안 목록 조회", description = "사찰의 도안을 모두 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<List<StampDesignResponse>> listDesigns(
		CurrentAccount operator, UUID templeUuid);
}
