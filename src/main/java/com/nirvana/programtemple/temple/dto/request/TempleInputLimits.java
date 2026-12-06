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

	private TempleInputLimits() {
	}
}
