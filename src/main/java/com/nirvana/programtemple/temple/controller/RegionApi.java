package com.nirvana.programtemple.temple.controller;

import java.util.List;

import com.nirvana.programtemple.temple.dto.response.RegionResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// RegionController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "지역", description = "접근 권한: 로그인 없이 누구나. 사찰에 쓰는 지역(시도) 코드")
interface RegionApi {

	@Operation(summary = "지역 목록 조회", description = "사용할 수 있는 지역 코드를 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true)
	})
	com.nirvana.programtemple.common.response.ApiResponse<List<RegionResponse>> listRegions();
}
