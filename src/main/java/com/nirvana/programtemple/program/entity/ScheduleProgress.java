package com.nirvana.programtemple.program.entity;

// 회차의 진행 단계. 입실·퇴실 일시로 계산하며 저장하지 않는다 (PRG-S-013)
public enum ScheduleProgress {
	UPCOMING,
	IN_PROGRESS,
	ENDED
}
