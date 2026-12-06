package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.SCHEDULE_CAPACITY_MIN;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nirvana.programtemple.program.entity.ScheduleSlot;

import jakarta.validation.constraints.Min;

// PATCH: 보내지 않은(null) 항목은 바꾸지 않는다
public record UpdateProgramScheduleRequest(
	LocalDate operationStartDate,
	LocalDate operationEndDate,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
	@Min(SCHEDULE_CAPACITY_MIN) Integer maxCapacity
) {

	public ScheduleSlot applyTo(ScheduleSlot currentSlot) {
		return currentSlot.change(operationStartDate, operationEndDate, startTime, endTime);
	}
}
