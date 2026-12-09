package com.nirvana.programtemple.temple.dto.response;

import com.nirvana.programtemple.temple.entity.BusinessApprovalRequest;
import com.nirvana.programtemple.temple.entity.RegistrationType;

// 내 사찰 화면의 "등록번호 · 증빙 서류 (관리자 승인 값 · 읽기 전용)" (#73)
// 사찰 운영자 본인에게만 내보낸다. 사용자(공개) 응답에는 넣지 않는다 (TEM-U-005)
public record MyTempleBusinessResponse(
	RegistrationType registrationType,
	String registrationNumber,
	String certificateMediaUuid
) {

	public static MyTempleBusinessResponse from(BusinessApprovalRequest request) {
		return new MyTempleBusinessResponse(
			request.getRegistrationType(),
			request.getRegistrationNumber(),
			request.getCertificateMediaUuid());
	}
}
