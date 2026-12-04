package com.nirvana.programtemple.program.dto.request;

import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;

import jakarta.validation.constraints.NotNull;

public record ChangeProgramScheduleStatusRequest(
	@NotNull ProgramScheduleStatus status
) {
}
