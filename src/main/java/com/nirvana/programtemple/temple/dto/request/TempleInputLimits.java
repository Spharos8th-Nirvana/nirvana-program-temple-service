package com.nirvana.programtemple.temple.dto.request;

// 사찰 입력값 제한. 길이는 DDL(04_temple.sql) 의 VARCHAR 크기를 그대로 따른다
public final class TempleInputLimits {

	public static final int NAME_MAX = 100;
	public static final int REGION_MAX = 20;
	public static final int POSTAL_CODE_MAX = 10;
	public static final int ADDRESS_MAX = 255;
	public static final int ADDRESS_DETAIL_MAX = 255;
	public static final int CONTACT_NUMBER_MAX = 30;

	// DECIMAL(10, 7): 정수 3자리, 소수 7자리
	public static final int COORDINATE_INTEGER_DIGITS = 3;
	public static final int COORDINATE_FRACTION_DIGITS = 7;
	public static final String LATITUDE_MIN = "-90";
	public static final String LATITUDE_MAX = "90";
	public static final String LONGITUDE_MIN = "-180";
	public static final String LONGITUDE_MAX = "180";

	// DDL CK_temples_capacity: 1 이상
	public static final int CAPACITY_MIN = 1;

	// 사찰 이미지 (#25). 탭당 최대 장수는 12/9 확정. mediaUrl 길이는 docs/sql/261208_temple_media_url.sql
	public static final int IMAGES_PER_USAGE_MAX = 10;
	public static final int IMAGES_TOTAL_MAX = IMAGES_PER_USAGE_MAX * 2;
	public static final int MEDIA_URL_MAX = 500;

	// [임의] 상태 변경 사유 최대 길이 (통합본 19번은 길이를 정하지 않음)
	public static final int STATUS_REASON_MAX = 255;

	// 취소·환불 정책 (#72). 값 범위는 DDL CK_cancellationPolicyRules. 구간 최대 수는 정책 문서에 없어 임의로 둔다
	public static final int POLICY_DEADLINE_DAYS_MIN = 0;
	public static final int REFUND_RATE_MIN = 0;
	public static final int REFUND_RATE_MAX = 100;
	// [임의] 구간 최대 10줄
	public static final int POLICY_RULES_MAX = 10;

	private TempleInputLimits() {
	}
}
