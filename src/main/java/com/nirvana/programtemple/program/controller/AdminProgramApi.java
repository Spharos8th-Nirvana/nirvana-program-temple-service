package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.AdminProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.SuspendProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 관리자 프로그램 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 AdminProgramController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "관리자 프로그램", description = "플랫폼 관리자의 프로그램 조회와 운영 중지·재개")
interface AdminProgramApi {
	@Operation(summary = "프로그램 목록",
		description = "접근 권한: ADMIN. 모든 사찰·상태의 프로그램을 조회한다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (관리자 계정이 아님)")
	})
	ApiResponse<PageResponse<ProgramSummaryResponse>> listPrograms(AdminProgramSearchRequest condition,
		PageQuery pageQuery);

	@Operation(summary = "프로그램 상세",
		description = "접근 권한: ADMIN.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (관리자 계정이 아님)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<ProgramManagementResponse> getProgram(UUID programUuid);

	@Operation(summary = "프로그램 운영 중지",
		description = "접근 권한: ADMIN. 판매 목록·신규 예약에서 빠지고 기존 예약은 유지된다. 사유 필수. 운영자는 다시 판매로 바꿀 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "중지 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (관리자 계정이 아님)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<ProgramManagementResponse> suspendProgram(CurrentAccount admin, UUID programUuid,
		SuspendProgramRequest request);

	@Operation(summary = "프로그램 운영 재개",
		description = "접근 권한: ADMIN. 관리자 운영 중지를 푼다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "재개 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (관리자 계정이 아님)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<ProgramManagementResponse> resumeProgram(UUID programUuid);
}
