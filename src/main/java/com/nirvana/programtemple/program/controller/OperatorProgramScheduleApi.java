package com.nirvana.programtemple.program.controller;

import java.util.UUID;

import org.springframework.http.ResponseEntity;

import com.nirvana.internalauth.CurrentAccount;
import com.nirvana.programtemple.common.response.ApiResponse;
import com.nirvana.programtemple.program.dto.request.ChangeProgramScheduleStatusRequest;
import com.nirvana.programtemple.program.dto.request.CreateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.request.CreateRecurringSchedulesRequest;
import com.nirvana.programtemple.program.dto.request.UpdateProgramScheduleRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.dto.response.RecurringSchedulesResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

// 사찰 운영자 회차 API (Swagger 문서용, #138)
// 매핑·검증 애너테이션은 OperatorProgramScheduleController 에 두고, 여기에는 문서 애너테이션만 둔다
@Tag(name = "운영자 프로그램 회차", description = "사찰 운영자의 회차 등록·반복 등록·수정·상태 변경·삭제")
interface OperatorProgramScheduleApi {
	@Operation(summary = "회차 등록",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleCreate. "
			+ "회차 박수는 프로그램 박수와 같아야 하고, 같은 시간대 판매 중 회차 정원의 합이 사찰 동시 수용 인원을 넘을 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "201", description = "등록 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_SCHEDULE_PERIOD, "
				+ "SCHEDULE_IN_PAST, SCHEDULE_OUT_OF_PROGRAM_PERIOD, SCHEDULE_NIGHTS_MISMATCH"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "SCHEDULE_SLOT_DUPLICATED, TEMPLE_CAPACITY_NOT_SET, "
				+ "CONCURRENT_CAPACITY_EXCEEDED, CONFLICT"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<ProgramScheduleResponse> createSchedule(CurrentAccount operator, UUID programUuid,
		CreateProgramScheduleRequest request);

	@Operation(summary = "회차 반복 등록",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleCreate. "
			+ "첫 회차 기준으로 repeatUntil 까지 고른 요일마다 만든다. 한 번에 100회차까지이며, 지난 날짜·이미 있는 시각은 만들지 않고 skippedDates 로 돌려준다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "201", description = "등록 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_SCHEDULE_PERIOD, "
				+ "SCHEDULE_OUT_OF_PROGRAM_PERIOD, SCHEDULE_NIGHTS_MISMATCH, TOO_MANY_RECURRING_SCHEDULES"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "TEMPLE_CAPACITY_NOT_SET, CONCURRENT_CAPACITY_EXCEEDED, CONFLICT"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<RecurringSchedulesResponse> createRecurringSchedules(CurrentAccount operator, UUID programUuid,
		CreateRecurringSchedulesRequest request);

	@Operation(summary = "회차 수정",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleUpdate. "
			+ "예약이 있는 회차는 날짜를 바꾸거나 정원을 줄일 수 없다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "200", description = "수정 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "VALIDATION_FAILED, INVALID_REQUEST, INVALID_SCHEDULE_PERIOD, "
				+ "SCHEDULE_IN_PAST, SCHEDULE_OUT_OF_PROGRAM_PERIOD, SCHEDULE_NIGHTS_MISMATCH"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND, SCHEDULE_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "SCHEDULE_HAS_BOOKINGS, SCHEDULE_SLOT_DUPLICATED, "
				+ "TEMPLE_CAPACITY_NOT_SET, CONCURRENT_CAPACITY_EXCEEDED, CONFLICT"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가·예약 서비스 호출 실패)")
	})
	ApiResponse<ProgramScheduleResponse> updateSchedule(CurrentAccount operator, UUID programUuid, UUID scheduleUuid,
		UpdateProgramScheduleRequest request);

	@Operation(summary = "회차 상태 변경",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleStatusUpdate. "
			+ "판매를 다시 열 때 사찰 동시 수용 인원을 다시 확인한다.")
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
			responseCode = "404", description = "PROGRAM_NOT_FOUND, SCHEDULE_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "TEMPLE_CAPACITY_NOT_SET, CONCURRENT_CAPACITY_EXCEEDED, CONFLICT"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가 서비스 호출 실패)")
	})
	ApiResponse<ProgramScheduleResponse> changeScheduleStatus(CurrentAccount operator, UUID programUuid,
		UUID scheduleUuid, ChangeProgramScheduleStatusRequest request);

	@Operation(summary = "회차 삭제",
		description = "접근 권한: OPERATOR(사찰 OWNER 또는 해당 작업 권한을 가진 운영자). 작업 권한 scheduleUpdate. 오픈 전 회차는 바로 지운다. "
			+ "오픈한 회차는 예약 이력이 없고 오픈 후 1주일 안일 때만 지울 수 있다.")
	@ApiResponses({
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "204", description = "삭제 성공", useReturnTypeSchema = true),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "400", description = "INVALID_REQUEST"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "401", description = "UNAUTHORIZED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "403", description = "FORBIDDEN (운영자 계정이 아니거나 이 사찰에 대한 권한이 없음)"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "404", description = "PROGRAM_NOT_FOUND, SCHEDULE_NOT_FOUND"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "409", description = "SCHEDULE_HAS_BOOKING_HISTORY, SCHEDULE_DELETE_PERIOD_PASSED"),
		@io.swagger.v3.oas.annotations.responses.ApiResponse(
			responseCode = "500", description = "INTERNAL_SERVER_ERROR (Member 인가·예약 서비스 호출 실패)")
	})
	ResponseEntity<Void> deleteSchedule(CurrentAccount operator, UUID programUuid, UUID scheduleUuid);
}
