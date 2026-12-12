package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 관리자 회차 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 AdminProgramScheduleController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "관리자 프로그램 회차", description = "플랫폼 관리자의 회차 조회")
interface AdminProgramScheduleApi {
	@Operation(summary = "프로그램 회차 목록",
		description = "접근 권한: ADMIN. 모든 상태의 회차를 조회한다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (관리자 계정이 아님)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<PageResponse<ProgramScheduleResponse>> listSchedules(UUID programUuid, ScheduleSearchRequest condition,
		PageQuery pageQuery);
}
