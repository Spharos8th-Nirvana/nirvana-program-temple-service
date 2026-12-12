package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import com.nirvana.programtemple.common.request.CursorQuery;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.common.response.CursorResponse;
import com.nirvana.programtemple.program.dto.request.ProgramSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramDetailResponse;
import com.nirvana.programtemple.program.dto.response.ProgramSummaryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 일반 사용자 프로그램 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 UserProgramController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "사용자 프로그램", description = "판매 중인 프로그램 조회")
interface UserProgramApi {
	@Operation(summary = "판매 중 프로그램 목록",
		description = "접근 권한: 공개(로그인 불필요). 판매 중인 프로그램만 최신 등록 순으로 준다. 무한 스크롤: 첫 요청은 cursor 없이, 다음 요청은 응답의 nextCursor 를 그대로 cursor 로 보낸다. hasNext=false 면 끝. 검색 결과는 최대 1만 건.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST(잘못된 cursor)")
	})
	ApiResponse<CursorResponse<ProgramSummaryResponse>> listPrograms(ProgramSearchRequest condition,
		CursorQuery cursorQuery);

	@Operation(summary = "판매 중 프로그램 상세",
		description = "접근 권한: 공개(로그인 불필요). 판매 중이 아닌 프로그램은 찾을 수 없음으로 답한다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "조회 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND")
	})
	ApiResponse<ProgramDetailResponse> getProgram(UUID programUuid);
}
