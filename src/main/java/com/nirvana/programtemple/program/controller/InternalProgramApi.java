package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.response.InternalProgramResponse;
import com.nirvana.programtemple.program.dto.response.InternalProgramUsageResponse;
import com.nirvana.programtemple.program.dto.response.InternalScheduleResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 서비스 간 내부 프로그램 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 InternalProgramController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "내부 프로그램", description = "서비스 간 호출용 프로그램·회차 조회 (사찰·예약)")
interface InternalProgramApi {
	@Operation(summary = "사찰의 판매 중 프로그램 존재 여부",
		description = "접근 권한: 서비스 간 내부 호출. 인증 헤더 없이 부르며 게이트웨이로는 노출되지 않는다(결정 34). 사찰 서비스용.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST")
	})
	ApiResponse<InternalProgramUsageResponse> hasOnSalePrograms(UUID templeUuid);

	@Operation(summary = "프로그램 정보",
		description = "접근 권한: 서비스 간 내부 호출. 인증 헤더 없이 부르며 게이트웨이로는 노출되지 않는다(결정 34). 예약 서비스용.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<InternalProgramResponse> getProgram(UUID programUuid);

	@Operation(summary = "회차 정보와 판매 가능 여부",
		description = "접근 권한: 서비스 간 내부 호출. 인증 헤더 없이 부르며 게이트웨이로는 노출되지 않는다(결정 34). 예약 서비스용.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "SCHEDULE_NOT_FOUND")
	})
	ApiResponse<InternalScheduleResponse> getSchedule(UUID scheduleUuid);
}
