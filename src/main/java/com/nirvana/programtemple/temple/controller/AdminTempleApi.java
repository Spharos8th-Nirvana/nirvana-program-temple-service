package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.AdminChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.AdminTempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// AdminTempleController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "관리자 - 사찰", description = "접근 권한: ADMIN. 모든 상태의 사찰을 조회하고 일시 중지한다")
interface AdminTempleApi {

	@Operation(summary = "사찰 목록 조회", description = "모든 상태의 사찰을 조회한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<PageResponse<TempleSummaryResponse>> listTemples(
		AdminTempleSearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "사찰 상세 조회", description = "상태와 상관없이 조회한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> getTemple(UUID templeUuid);

	@Operation(summary = "사찰 일시 중지", description = "INACTIVE 로만 바꿀 수 있고 사유가 필요하다. 기존 예약은 취소하지 않는다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류, "
				+ "ADMIN_STATUS_NOT_ALLOWED: INACTIVE 가 아닌 상태 요청"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않음"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음"),
		@ApiResponse(responseCode = "409", description = "INVALID_TEMPLE_STATUS_TRANSITION: 지금 상태에서 바꿀 수 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> changeTempleStatus(
		CurrentAccount admin, UUID templeUuid, AdminChangeTempleStatusRequest request);
}
