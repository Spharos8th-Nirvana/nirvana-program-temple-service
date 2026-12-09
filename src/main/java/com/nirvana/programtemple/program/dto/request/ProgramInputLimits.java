package com.nirvana.programtemple.program.dto.request;

// 프로그램·회차 입력값 제한. 길이는 DDL(05_program.sql) 의 VARCHAR 크기, 최솟값은 CHECK 제약을 따른다
public final class ProgramInputLimits {

	public static final int NAME_MAX = 150;
	public static final int DIET_TYPE_MAX = 50;
	public static final int INTENSITY_MAX = 20;
	public static final int SUMMARY_MAX = 200;
	public static final int CONTACT_EMAIL_MAX = 254;

	// programTimetables.title, description
	public static final int TIMETABLE_TITLE_MAX = 100;
	public static final int TIMETABLE_DESCRIPTION_MAX = 500;

	// CK_programTimetables_dayNo
	public static final int TIMETABLE_DAY_NO_MIN = 1;

	// CK_programs_price, CK_programs_nights
	public static final int PRICE_MIN = 0;
	public static final int NIGHTS_MIN = 0;

	// CK_programSchedules_capacity
	public static final int SCHEDULE_CAPACITY_MIN = 1;

	// 회차 시각 형식. 컨벤션 04 의 예시(14:00)를 따른다
	public static final String TIME_PATTERN = "HH:mm";

	private ProgramInputLimits() {
	}

	// [임의] programMedia.mediaUrl 칸 길이 (Media 서비스 mediaUrl 과 같게)
	public static final int MEDIA_URL_MAX = 500;
}
