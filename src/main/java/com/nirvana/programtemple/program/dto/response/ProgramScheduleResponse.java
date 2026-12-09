package com.nirvana.programtemple.program.dto.response;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.entity.ScheduleProgress;
import com.nirvana.programtemple.program.entity.ScheduleSlot;

// 날짜·시각은 한국 현지 값 그대로, 오프셋 없이 내보낸다 (컨벤션 04)
public record ProgramScheduleResponse(
	String scheduleUuid,
	LocalDate operationStartDate,
	LocalDate operationEndDate,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
	Integer maxCapacity,
	ProgramScheduleStatus status,
	ScheduleProgress progress
) {

	public static ProgramScheduleResponse from(ProgramSchedule schedule) {
		ScheduleSlot slot = schedule.getSlot();
		return new ProgramScheduleResponse(
			schedule.getUuid(),
			slot.getOperationStartDate(),
			slot.getOperationEndDate(),
			slot.getStartTime(),
			slot.getEndTime(),
			schedule.getMaxCapacity(),
			schedule.getStatus(),
			slot.progressAt(KstDateTimes.now()));
	}
}
