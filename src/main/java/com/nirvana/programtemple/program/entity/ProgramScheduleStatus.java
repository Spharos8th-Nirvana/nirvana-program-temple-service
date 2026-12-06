package com.nirvana.programtemple.program.entity;

public enum ProgramScheduleStatus {
	ACTIVE,
	SUSPENDED,
	INACTIVE;

	// 예약을 받을 수 있는 상태인지. 이 값이 바뀔 때만 saleVersion 을 올린다 (DDL programSchedules)
	public boolean isSellable() {
		return this == ACTIVE;
	}
}
