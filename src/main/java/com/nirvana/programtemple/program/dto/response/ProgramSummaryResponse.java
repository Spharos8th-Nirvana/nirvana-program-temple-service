package com.nirvana.programtemple.program.dto.response;

import com.nirvana.programtemple.program.client.TempleBrief;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

public record ProgramSummaryResponse(
	String programUuid,
	String templeUuid,
	String templeName,
	String region,
	String name,
	ProgramCategory category,
	Integer adultPrice,
	Integer youthPrice,
	Integer nights,
	Boolean languageSupport,
	ProgramStatus status,
	String thumbnailUrl
) {

	// temple 은 없을 수 있다(삭제된 사찰). 그때 사찰명·지역은 null. 대표 이미지가 없으면 thumbnailUrl 은 null
	public static ProgramSummaryResponse from(Program program, TempleBrief temple, String thumbnailUrl) {
		return new ProgramSummaryResponse(
			program.getUuid(),
			program.getTempleUuid(),
			temple == null ? null : temple.name(),
			temple == null ? null : temple.region(),
			program.getName(),
			program.getCategory(),
			program.getAdultPrice(),
			program.getYouthPrice(),
			program.getNights(),
			program.getLanguageSupport(),
			program.getStatus(),
			thumbnailUrl);
	}
}
