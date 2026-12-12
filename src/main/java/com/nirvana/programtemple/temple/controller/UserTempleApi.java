package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.temple.dto.request.TempleSearchRequest;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;
import com.nirvana.programtemple.temple.dto.response.TempleSummaryResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// UserTempleController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "사찰", description = "접근 권한: 로그인 없이 누구나. 공개 상태(ACTIVE, INACTIVE) 사찰 조회")
interface UserTempleApi {

	@Operation(summary = "공개 사찰 목록 조회", description = "ACTIVE·INACTIVE 사찰만 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류")
	})
	com.nirvana.programtemple.common.response.ApiResponse<PageResponse<TempleSummaryResponse>> listTemples(
		TempleSearchRequest condition, PageQuery pageQuery);

	@Operation(summary = "공개 사찰 상세 조회", description = "공개 상태가 아니면 404")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400", description = "INVALID_REQUEST: 경로·값의 형식이 잘못됨"),
		@ApiResponse(responseCode = "404",
			description = "TEMPLE_NOT_FOUND: 사찰 없음, TEMPLE_NOT_VISIBLE: 공개 상태가 아님")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> getTemple(UUID templeUuid);
}
