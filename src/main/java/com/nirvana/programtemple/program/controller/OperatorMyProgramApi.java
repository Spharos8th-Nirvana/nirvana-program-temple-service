package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.program.dto.request.MyProgramSearchRequest;
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 사찰 운영자 내 프로그램 조회 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 OperatorMyProgramController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "운영자 내 프로그램 조회", description = "사찰 운영자가 내 사찰 프로그램·회차를 판매 상태와 상관없이 조회")
interface OperatorMyProgramApi {
	@Operation(summary = "내 사찰 프로그램 목록",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programRead.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "TEMPLE_NOT_FOUND (운영자의 사찰이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<PageResponse<ProgramSummaryResponse>> listMyPrograms(CurrentAccount operator,
		MyProgramSearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "내 사찰 프로그램 상세",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programRead. 일정표·이미지를 함께 준다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "TEMPLE_NOT_FOUND, PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<ProgramManagementResponse> getMyProgram(CurrentAccount operator, UUID programUuid);

	@Operation(summary = "내 사찰 프로그램의 회차 목록",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleRead. 모든 상태의 회차를 준다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "TEMPLE_NOT_FOUND, PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<PageResponse<ProgramScheduleResponse>> listMySchedules(CurrentAccount operator, UUID programUuid,
		ScheduleSearchRequest condition, PageQuery pageQuery);
}
