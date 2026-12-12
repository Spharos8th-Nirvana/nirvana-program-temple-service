package com.nirvana.programtemple.temple.controller;

import java.util.UUID;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.temple.dto.request.ChangeTempleStatusRequest;
import com.nirvana.programtemple.temple.dto.request.CreateTempleRequest;
import com.nirvana.programtemple.temple.dto.request.UpdateTempleRequest;
import com.nirvana.programtemple.temple.dto.response.MyTempleResponse;
import com.nirvana.programtemple.temple.dto.response.TempleDetailResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// OperatorTempleController 의 API 문서. 매핑과 파라미터 어노테이션은 컨트롤러에 있다
@Tag(name = "운영자 - 사찰", description = "접근 권한: OPERATOR(사찰 OWNER). 내 사찰 조회·등록·수정·상태 변경")
interface OperatorTempleApi {

	@Operation(summary = "내 사찰 조회", description = "상태와 상관없이 보고 사업자 정보를 함께 돌려준다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 등록한 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<MyTempleResponse> getMyTemple(CurrentAccount operator);

	@Operation(summary = "사찰 등록", description = "사업자 승인을 받은 운영자만 등록한다")
	@ApiResponses({
		@ApiResponse(responseCode = "201", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류, "
				+ "INVALID_REGION: 사용할 수 없는 지역 코드"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403",
			description = "FORBIDDEN: 계정 유형이 맞지 않음, BUSINESS_NOT_APPROVED: 사업자 승인 전"),
		@ApiResponse(responseCode = "409", description = "TEMPLE_ALREADY_REGISTERED: 이미 사찰이 등록된 사업자")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> createTemple(
		CurrentAccount operator, CreateTempleRequest request);

	@Operation(summary = "사찰 정보 수정", description = "보낸 값만 바꾼다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류, "
				+ "INVALID_REGION: 사용할 수 없는 지역 코드"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> updateTemple(
		CurrentAccount operator, UUID templeUuid, UpdateTempleRequest request);

	@Operation(summary = "사찰 상태 변경", description = "판매 중 프로그램·진행 중 예약이 있으면 일시 중지·종료가 막힌다")
	@ApiResponses({
		@ApiResponse(responseCode = "200", description = "성공", useReturnTypeSchema = true),
		@ApiResponse(responseCode = "400",
			description = "VALIDATION_FAILED: 입력값 오류, INVALID_REQUEST: 요청 형식 오류"),
		@ApiResponse(responseCode = "401", description = "UNAUTHORIZED: 로그인 정보 없음"),
		@ApiResponse(responseCode = "403", description = "FORBIDDEN: 계정 유형이 맞지 않거나 이 사찰의 담당이 아님"),
		@ApiResponse(responseCode = "404", description = "TEMPLE_NOT_FOUND: 사찰 없음"),
		@ApiResponse(responseCode = "409",
			description = "INVALID_TEMPLE_STATUS_TRANSITION: 지금 상태에서 바꿀 수 없음, "
				+ "TEMPLE_HAS_ON_SALE_PROGRAMS: 판매 중 프로그램 있음, "
				+ "TEMPLE_HAS_ACTIVE_BOOKINGS: 진행 중 예약 있음")
	})
	com.nirvana.programtemple.common.response.ApiResponse<TempleDetailResponse> changeTempleStatus(
		CurrentAccount operator, UUID templeUuid, ChangeTempleStatusRequest request);
}
