package com.nirvana.programtemple.program.entity;

// 회차의 최종 판매 가능 여부 (PRG-X-006). 프로그램·사찰·관리자 조건을 모두 따져 Program 이 계산해 예약에 보낸다
// 사유 하나가 풀려도 다른 사유가 남아 있으면 팔 수 없다
public record ScheduleSale(boolean bookable, ScheduleCloseType closeType) {

	private static final ScheduleSale OPEN = new ScheduleSale(true, null);

	// gate 가 없으면(사본이 아직 없는 사찰) 사찰이 ACTIVE 인지 알 수 없어 팔지 않는다
	public static ScheduleSale of(Program program, ProgramSchedule schedule, TempleGate gate) {
		if (schedule.getDeletedAt() != null) {
			return closed(ScheduleCloseType.SCHEDULE_DELETED);
		}
		if (Boolean.TRUE.equals(program.getAdminSuspended())) {
			return closed(ScheduleCloseType.ADMIN_SUSPENDED);
		}
		if (gate != null && gate.isStatusChanging()) {
			return closed(ScheduleCloseType.TEMPLE_STATUS_CHANGING);
		}
		if (gate == null || gate.getStatus() != TempleGateStatus.ACTIVE) {
			return closed(ScheduleCloseType.TEMPLE_NOT_ACTIVE);
		}
		if (program.getStatus() != ProgramStatus.ACTIVE) {
			return closed(ScheduleCloseType.PROGRAM_SUSPENDED);
		}
		if (!schedule.getStatus().isSellable()) {
			return closed(ScheduleCloseType.SCHEDULE_SUSPENDED);
		}
		return OPEN;
	}

	private static ScheduleSale closed(ScheduleCloseType closeType) {
		return new ScheduleSale(false, closeType);
	}
}
