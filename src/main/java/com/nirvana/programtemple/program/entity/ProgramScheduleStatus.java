package com.nirvana.programtemple.program.entity;

public enum ProgramScheduleStatus {
	ACTIVE,
	SUSPENDED,
	INACTIVE;

	// 회차 자체가 예약을 받는 상태인지. 최종 판매 가능 여부는 ScheduleSale 이 프로그램·사찰 조건까지 보고 정한다
	public boolean isSellable() {
		return this == ACTIVE;
	}
}
