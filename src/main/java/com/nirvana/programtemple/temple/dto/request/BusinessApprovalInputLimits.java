package com.nirvana.programtemple.temple.dto.request;

// 사업자 승인 신청 입력값 제한. 길이는 DDL(04_temple.sql) businessApprovalRequests 를 따른다
public final class BusinessApprovalInputLimits {

	// [임의] 사업자등록번호·고유번호 모두 하이픈 없이 숫자 10자리로 받는다
	public static final String REGISTRATION_NUMBER_PATTERN = "\\d{10}";
	public static final int BUSINESS_NAME_MAX = 150;
	public static final int REPRESENTATIVE_NAME_MAX = 100;
	public static final int REJECT_REASON_MAX = 500;

	private BusinessApprovalInputLimits() {
	}
}
