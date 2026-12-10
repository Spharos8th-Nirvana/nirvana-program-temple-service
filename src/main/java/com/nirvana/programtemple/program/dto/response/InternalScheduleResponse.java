package com.nirvana.programtemple.program.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.entity.ScheduleCloseType;
import com.nirvana.programtemple.program.entity.ScheduleSale;

// 다른 서비스(예약 등)에 주는 회차 정보. bookable 은 프로그램·사찰·관리자 조건까지 본 최종 판매 가능 여부 (PRG-X-006)
public record InternalScheduleResponse(
	String scheduleUuid,
	String programUuid,
	String templeUuid,
	LocalDate startDate,
	LocalDate endDate,
	LocalTime startTime,
	LocalTime endTime,
	Integer capacity,
	ProgramScheduleStatus status,
	boolean bookable,
	ScheduleCloseType closeType) {

	public static InternalScheduleResponse of(ProgramSchedule schedule, ScheduleSale sale) {
		return new InternalScheduleResponse(schedule.getUuid(), schedule.getProgram().getUuid(),
			schedule.getProgram().getTempleUuid(), schedule.getSlot().getOperationStartDate(),
			schedule.getSlot().getOperationEndDate(), schedule.getSlot().getStartTime(),
			schedule.getSlot().getEndTime(), schedule.getMaxCapacity(), schedule.getStatus(), sale.bookable(),
			sale.closeType());
	}
}
