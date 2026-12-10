package com.nirvana.programtemple.common.authorization;

// 운영자 업무 권한을 확인할 작업 이름. code 는 Member 인가 API(OperatorAction)의 값과 같다 (MEM-27)
// Member 목록에 삭제가 없어서 삭제는 아래처럼 다른 작업으로 본다
public enum OperatorAction {

	// 조회. Member 기본 권한상 모든 역할이 가진다 (PRG-A-003)
	TEMPLE_READ("templeRead"),
	PROGRAM_READ("programRead"),
	SCHEDULE_READ("scheduleRead"),

	// 사찰 정보 수정·상태 변경은 OWNER 전용이다 (MEM-22, TEM-U-001)
	TEMPLE_UPDATE("templeUpdate"),
	// 사찰 삭제도 여기로 본다. 사찰은 지우지 않고 CLOSED 로 바꾼다 (decisions/0015)
	TEMPLE_STATUS_UPDATE("templeStatusUpdate"),

	PROGRAM_CREATE("programCreate"),
	// 프로그램 삭제도 여기로 본다 (PRG-P-010)
	PROGRAM_UPDATE("programUpdate"),
	PROGRAM_STATUS_UPDATE("programStatusUpdate"),

	SCHEDULE_CREATE("scheduleCreate"),
	// [12/6 수연] 회차 삭제도 여기로 본다
	SCHEDULE_UPDATE("scheduleUpdate"),
	SCHEDULE_STATUS_UPDATE("scheduleStatusUpdate");

	private final String code;

	OperatorAction(String code) {
		this.code = code;
	}

	public String code() {
		return code;
	}
}
