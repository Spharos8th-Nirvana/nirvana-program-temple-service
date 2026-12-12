package com.nirvana.programtemple.temple.controller;

import java.util.List;
import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.temple.dto.request.ReplaceTempleImagesRequest;
import com.nirvana.programtemple.temple.dto.response.TempleImageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// OperatorTempleImageController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "운영자 - 사찰 이미지", description = "접근 권한: OPERATOR(사찰 OWNER). 사찰 이미지 목록을 교체한다")
interface OperatorTempleImageApi {

	@Operation(summary = "이미지 목록 교체", description = "보낸 목록으로 통째 교체한다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류, "
				+ "TOO_MANY_TEMPLE_IMAGES: 탭마다 10장 초과, "
				+ "INVALID_REPRESENTATIVE_IMAGE: 대표 이미지가 1장이 아님, "
				+ "DUPLICATE_TEMPLE_IMAGE: 같은 이미지 중복, INVALID_MEDIA_URL: 이미지 주소 "
				+ "형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<List<TempleImageResponse>> replaceImages(
		CurrentAccount operator, UUID templeUuid, ReplaceTempleImagesRequest request);
}
