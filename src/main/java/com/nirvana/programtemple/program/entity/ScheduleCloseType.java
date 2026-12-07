package com.nirvana.programtemple.program.entity;

// 회차를 팔 수 없는 이유 (ScheduleSaleStatusChanged.closeType, PRG-X-006)
// [임의] 값 목록. 예약 담당과 확정 필요 (#23). 이유가 여럿이면 위에 있는 것 하나를 보낸다
public enum ScheduleCloseType {
	SCHEDULE_DELETED,
	ADMIN_SUSPENDED,
	TEMPLE_STATUS_CHANGING,
	TEMPLE_NOT_ACTIVE,
	PROGRAM_SUSPENDED,
	SCHEDULE_SUSPENDED
}
