package com.nirvana.programtemple.program.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.programtemple.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ProgramErrorCode implements ErrorCode {

	PROGRAM_NOT_FOUND(HttpStatus.NOT_FOUND, "프로그램을 찾을 수 없습니다."),
	INVALID_PROGRAM_PERIOD(HttpStatus.BAD_REQUEST, "운영 종료일은 시작일보다 빠를 수 없습니다."),
	PROGRAM_ADMIN_SUSPENDED(HttpStatus.CONFLICT, "관리자가 중지한 프로그램은 다시 판매할 수 없습니다."),
	PROGRAM_HAS_ONGOING_BOOKINGS(HttpStatus.CONFLICT, "진행 중인 예약이 있어 판매를 중지할 수 없습니다."),
	PROGRAM_HAS_SCHEDULES(HttpStatus.CONFLICT, "회차가 남아 있는 프로그램은 삭제할 수 없습니다."),
	SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, "회차를 찾을 수 없습니다."),
	INVALID_SCHEDULE_PERIOD(HttpStatus.BAD_REQUEST, "회차의 끝 날짜·시각은 시작보다 빠를 수 없습니다."),
	SCHEDULE_SLOT_DUPLICATED(HttpStatus.CONFLICT, "같은 시작 시각의 회차가 이미 있습니다."),
	CANCELLATION_POLICY_REQUIRED(HttpStatus.CONFLICT,
		"사찰에 취소·환불 정책이 없어 프로그램을 등록할 수 없습니다. 사찰의 취소·환불 정책을 먼저 등록해 주세요."),
	TEMPLE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "프로그램을 등록할 수 없는 사찰입니다."),
	SCHEDULE_IN_PAST(HttpStatus.BAD_REQUEST, "이미 지난 시각으로 회차를 열거나 옮길 수 없습니다."),
	SCHEDULE_OUT_OF_PROGRAM_PERIOD(HttpStatus.BAD_REQUEST, "회차 입실일이 프로그램 운영 기간을 벗어납니다."),
	TOO_MANY_RECURRING_SCHEDULES(HttpStatus.BAD_REQUEST, "반복 등록은 한 번에 100회차까지 만들 수 있습니다."),
	TEMPLE_CAPACITY_NOT_SET(HttpStatus.CONFLICT, "사찰의 동시간 최대 수용 인원이 설정되지 않아 회차를 열 수 없습니다."),
	CONCURRENT_CAPACITY_EXCEEDED(HttpStatus.CONFLICT, "같은 시간대 회차 정원의 합이 사찰의 동시간 최대 수용 인원을 넘습니다."),
	SCHEDULE_HAS_BOOKINGS(HttpStatus.CONFLICT, "예약이 있는 회차는 날짜를 바꾸거나 정원을 줄일 수 없습니다."),
	SCHEDULE_HAS_BOOKING_HISTORY(HttpStatus.CONFLICT, "예약이 확인되어 삭제할 수 없습니다."),
	SCHEDULE_DELETE_PERIOD_PASSED(HttpStatus.CONFLICT, "오픈한 지 1주일이 지난 회차는 삭제할 수 없습니다. 판매를 중지해 주세요."),
	INVALID_TIMETABLE(HttpStatus.BAD_REQUEST,
		"일정표가 올바르지 않습니다. 일차는 1부터 박수+1까지, 시작 시각은 끝 시각보다 빨라야 하며 최대 30줄입니다."),
	INVALID_PROGRAM_IMAGES(HttpStatus.BAD_REQUEST,
		"이미지가 올바르지 않습니다. 최대 10장이며 대표 이미지는 1장, 같은 이미지는 한 번만 넣을 수 있습니다."),
	PROGRAM_IMAGE_REQUIRED(HttpStatus.CONFLICT, "판매하려면 프로그램 이미지가 1장 이상 있어야 합니다."),
	SCHEDULE_NIGHTS_MISMATCH(HttpStatus.BAD_REQUEST, "당일형은 0박, 숙박형은 1박 이상의 회차만 열 수 있습니다."),
	PROGRAM_CATEGORY_LOCKED(HttpStatus.CONFLICT,
		"활성 회차가 있는 프로그램은 종류를 바꿀 수 없습니다. 회차를 정리한 뒤 바꿔 주세요.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
