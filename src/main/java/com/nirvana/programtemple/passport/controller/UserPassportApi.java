package com.nirvana.programtemple.passport.controller;

import java.util.List;
import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.passport.dto.response.PassportResponse;
import com.nirvana.programtemple.passport.dto.response.StampResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "내 패스포트", description = "접근 권한: USER")
interface UserPassportApi {

	@Operation(summary = "내 패스포트 조회", description = "패스포트와 받은 스탬프 수를 조회합니다. 패스포트가 없으면 만듭니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공",
				useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
				description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "FORBIDDEN")
	})
	ApiResponse<PassportResponse> getMyPassport(CurrentAccount user);

	@Operation(summary = "내 스탬프 목록 조회", description = "받은 스탬프를 최근에 받은 순서로 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공",
				useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
				description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "FORBIDDEN")
	})
	ApiResponse<List<StampResponse>> listMyStamps(CurrentAccount user);

	@Operation(summary = "내 스탬프 상세 조회", description = "본인이 받은 스탬프 한 장을 조회합니다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "조회 성공",
				useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
				description = "UNAUTHORIZED 또는 INVALID_INTERNAL_TOKEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "FORBIDDEN"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "STAMP_NOT_FOUND")
	})
	ApiResponse<StampResponse> getMyStamp(CurrentAccount user, UUID stampUuid);
}
