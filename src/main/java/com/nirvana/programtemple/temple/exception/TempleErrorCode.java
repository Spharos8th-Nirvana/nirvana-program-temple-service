package com.nirvana.programtemple.temple.exception;

import org.springframework.http.HttpStatus;

import com.nirvana.programtemple.common.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum TempleErrorCode implements ErrorCode {

	TEMPLE_NOT_FOUND(HttpStatus.NOT_FOUND, "사찰을 찾을 수 없습니다."),
	// 비노출 사찰(PREPARING·CLOSED) 상세. 프론트가 이 코드로 안내 문구를 보여 준다 (TD-06 A)
	// [논의 필요] 404 + 전용 코드로 충분한지, 사찰 이름 등 일부 정보도 내려야 하는지 (프론트)
	TEMPLE_NOT_VISIBLE(HttpStatus.NOT_FOUND, "현재 공개되지 않은 사찰입니다."),
	INVALID_REGION(HttpStatus.BAD_REQUEST, "사용할 수 없는 지역 코드입니다."),
	TEMPLE_ALREADY_REGISTERED(HttpStatus.CONFLICT, "이미 사찰이 등록된 사업자 정보입니다."),
	ADMIN_STATUS_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "관리자는 일시 중지(INACTIVE)로만 바꿀 수 있습니다."),
	CERTIFICATE_MEDIA_NOT_ATTACHABLE(HttpStatus.BAD_REQUEST, "증빙 파일을 사용할 수 없습니다. 파일을 다시 올려주세요."),
	MEDIA_SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "파일 서비스에 연결할 수 없습니다. 잠시 후 다시 시도해주세요."),
	INVALID_TEMPLE_STATUS_TRANSITION(HttpStatus.CONFLICT, "지금 상태에서는 요청한 상태로 바꿀 수 없습니다."),
	TEMPLE_HAS_ON_SALE_PROGRAMS(HttpStatus.CONFLICT, "판매 중인 프로그램이 있어 일시 중단할 수 없습니다."),
	TEMPLE_HAS_ACTIVE_BOOKINGS(HttpStatus.CONFLICT, "결제 대기 또는 확정된 예약이 있습니다."),

	// 사업자 승인 신청
	APPROVAL_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "사업자 승인 신청을 찾을 수 없습니다."),
	APPROVAL_REQUEST_ALREADY_PENDING(HttpStatus.CONFLICT, "이미 심사 중인 신청이 있습니다."),
	APPROVAL_REQUEST_CONTENT_CONFLICT(HttpStatus.CONFLICT, "이미 접수된 신청과 내용이 다릅니다."),
	APPROVAL_REQUEST_ALREADY_REVIEWED(HttpStatus.CONFLICT, "이미 처리된 신청입니다."),
	OPERATOR_ALREADY_APPROVED(HttpStatus.CONFLICT, "이미 사업자 승인을 받은 계정입니다."),
	BUSINESS_ALREADY_APPROVED(HttpStatus.CONFLICT, "이미 승인된 사업자 정보입니다."),
	BUSINESS_NOT_APPROVED(HttpStatus.FORBIDDEN, "사업자 승인 후 사찰을 등록할 수 있습니다."),

	// 사찰 이미지
	TOO_MANY_TEMPLE_IMAGES(HttpStatus.BAD_REQUEST, "이미지는 탭마다 최대 10장까지 등록할 수 있습니다."),
	INVALID_REPRESENTATIVE_IMAGE(HttpStatus.BAD_REQUEST, "대표 이미지는 정확히 1장이어야 합니다."),
	DUPLICATE_TEMPLE_IMAGE(HttpStatus.BAD_REQUEST, "같은 이미지를 두 번 등록할 수 없습니다."),
	INVALID_MEDIA_URL(HttpStatus.BAD_REQUEST, "이미지 주소 형식이 올바르지 않습니다."),

	// 취소·환불 정책
	DUPLICATE_POLICY_DEADLINE(HttpStatus.BAD_REQUEST, "같은 기한의 구간을 두 번 등록할 수 없습니다."),
	CANCELLATION_POLICY_NOT_FOUND(HttpStatus.NOT_FOUND, "등록된 취소·환불 정책이 없습니다."),

	// 스탬프 도안
	STAMP_DESIGN_NOT_FOUND(HttpStatus.NOT_FOUND, "스탬프 도안을 찾을 수 없습니다."),
	STAMP_DESIGN_NOT_DRAFT(HttpStatus.CONFLICT, "초안 상태의 도안만 수정하거나 활성화할 수 있습니다."),
	STAMP_DESIGN_MEDIA_ALREADY_USED(HttpStatus.CONFLICT, "이미 도안으로 쓰인 이미지입니다.");

	private final HttpStatus status;
	private final String message;

	@Override
	public String getCode() {
		return name();
	}
}
