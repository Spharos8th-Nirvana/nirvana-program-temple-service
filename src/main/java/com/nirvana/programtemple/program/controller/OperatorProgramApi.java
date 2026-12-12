package com.nirvana.programtemple.program.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramImagesRequest;
import com.nirvana.programtemple.program.dto.request.ReplaceProgramTimetablesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramRequest;
import com.nirvana.programtemple.program.dto.response.ProgramImageResponse;
import com.nirvana.programtemple.program.dto.response.ProgramManagementResponse;
import com.nirvana.programtemple.program.dto.response.ProgramTimetableResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 사찰 운영자 프로그램 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 OperatorProgramController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "운영자 프로그램", description = "사찰 운영자의 프로그램 등록·수정·상태 변경·삭제, 이미지·일정표 교체")
interface OperatorProgramApi {
	@Operation(summary = "프로그램 등록",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programCreate. "
			+ "판매 중지(SUSPENDED) 상태로 저장된다. 사찰에 적용 중인 취소·환불 정책이 있어야 하며, INACTIVE·CLOSED 사찰은 등록할 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "201", description = "등록 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_PROGRAM_PERIOD, "
				+ "TEMPLE_NOT_AVAILABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "CANCELLATION_POLICY_REQUIRED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<ProgramManagementResponse> createProgram(CurrentAccount operator, CreateProgramRequest request);

	@Operation(summary = "프로그램 정보 수정",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programUpdate. 보낸 값만 바꾼다. "
			+ "박수를 줄여 일정표 일차가 범위를 넘거나, 끝나지 않은 회차가 있는데 체험 유형을 바꾸면 거절한다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "수정 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_PROGRAM_PERIOD, "
				+ "INVALID_TIMETABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "PROGRAM_CATEGORY_LOCKED, CONFLICT"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<ProgramManagementResponse> updateProgram(CurrentAccount operator, UUID programUuid,
		UpdateProgramRequest request);

	@Operation(summary = "프로그램 판매 상태 변경",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programStatusUpdate. "
			+ "판매(ACTIVE)로 바꾸려면 이미지가 1장 이상 있어야 하고, 판매 중지는 진행 중인 예약이 없을 때만 된다. 관리자가 중지한 프로그램은 다시 판매할 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "변경 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "PROGRAM_HAS_ONGOING_BOOKINGS, PROGRAM_IMAGE_REQUIRED, "
				+ "PROGRAM_ADMIN_SUSPENDED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가·예약 서비스 호출 실패)")
	})
	ApiResponse<ProgramManagementResponse> changeProgramStatus(CurrentAccount operator, UUID programUuid,
		ChangeProgramStatusRequest request);

	@Operation(summary = "프로그램 등록 요청(판매 가능 검사)",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programUpdate. "
			+ "임시 저장한 프로그램이 판매 가능한지 검사만 한다. 통과하면 204 이고 상태는 바뀌지 않는다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "204", description = "판매 가능", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "PROGRAM_IMAGE_REQUIRED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ResponseEntity<Void> submitProgram(CurrentAccount operator, UUID programUuid);

	@Operation(summary = "프로그램 삭제",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programUpdate. 회차가 남아 있으면 지울 수 없다. "
			+ "오픈한 지 1주일이 지났거나 예약 이력이 있으면 행을 지우지 않고 판매 중지(SUSPENDED)로 바꾼다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "204", description = "삭제(또는 판매 중지) 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "PROGRAM_HAS_SCHEDULES"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가·예약 서비스 호출 실패)")
	})
	ResponseEntity<Void> deleteProgram(CurrentAccount operator, UUID programUuid);

	@Operation(summary = "프로그램 이미지 통째 교체",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programUpdate. 보낸 순서가 노출 순서다. "
			+ "판매 중인 프로그램은 이미지를 모두 비울 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "교체 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_PROGRAM_IMAGES"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "PROGRAM_IMAGE_REQUIRED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<List<ProgramImageResponse>> replaceImages(CurrentAccount operator, UUID programUuid,
		ReplaceProgramImagesRequest request);

	@Operation(summary = "프로그램 일정표 통째 교체",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 programUpdate. 기존 공통 일정표를 지우고 보낸 줄로 바꾼다. "
			+ "빈 배열이면 비운다. 최대 30줄.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "교체 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_TIMETABLE"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<List<ProgramTimetableResponse>> replaceTimetables(CurrentAccount operator, UUID programUuid,
		ReplaceProgramTimetablesRequest request);
}
