package com.nirvana.programtemple.program.dto.request;

import com.nirvana.programtemple.program.entity.ProgramStatus;

import jakarta.validation.constraints.NotNull;

public record ChangeProgramStatusRequest(
	@NotNull ProgramStatus status
) {
}
