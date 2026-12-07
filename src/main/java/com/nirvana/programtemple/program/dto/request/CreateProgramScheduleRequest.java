package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.SCHEDULE_CAPACITY_MIN;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSlot;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// 지난 시각의 회차는 만들 수 없다 (12/02 결정). 확인은 서비스가 한다
public record CreateProgramScheduleRequest(
	@NotNull LocalDate operationStartDate,
	@NotNull LocalDate operationEndDate,
	@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
	@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
	@NotNull @Min(SCHEDULE_CAPACITY_MIN) Integer maxCapacity
) {

	public ProgramSchedule toEntity(Program program, String operatorUuid) {
		return ProgramSchedule.builder()
			.program(program)
			.slot(ScheduleSlot.of(operationStartDate, operationEndDate, startTime, endTime))
			.maxCapacity(maxCapacity)
			.createdBy(operatorUuid)
			.build();
	}
}
