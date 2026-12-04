package com.nirvana.programtemple.program.dto.response;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

public record ProgramSummaryResponse(
	String programUuid,
	String templeUuid,
	String name,
	ProgramCategory category,
	Integer adultPrice,
	Integer youthPrice,
	Integer nights,
	ProgramStatus status
) {

	public static ProgramSummaryResponse from(Program program) {
		return new ProgramSummaryResponse(
			program.getUuid(),
			program.getTempleUuid(),
			program.getName(),
			program.getCategory(),
			program.getAdultPrice(),
			program.getYouthPrice(),
			program.getNights(),
			program.getStatus());
	}
}
