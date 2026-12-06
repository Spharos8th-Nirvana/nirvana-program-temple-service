package com.nirvana.programtemple.program.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;

// 일반 사용자용 상세. 판매 상태·관리자 중지 정보는 내보내지 않는다
public record ProgramDetailResponse(
	String programUuid,
	String templeUuid,
	String name,
	ProgramCategory category,
	String description,
	String summary,
	Integer adultPrice,
	Integer youthPrice,
	Integer nights,
	String dietType,
	Boolean languageSupport,
	String intensity,
	LocalDate startDate,
	LocalDate endDate,
	String rules,
	String preparation,
	String contactEmail,
	List<ProgramTimetableResponse> timetables
) {

	public static ProgramDetailResponse from(Program program, List<ProgramTimetableResponse> timetables) {
		return new ProgramDetailResponse(
			program.getUuid(),
			program.getTempleUuid(),
			program.getName(),
			program.getCategory(),
			program.getDescription(),
			program.getSummary(),
			program.getAdultPrice(),
			program.getYouthPrice(),
			program.getNights(),
			program.getDietType(),
			program.getLanguageSupport(),
			program.getIntensity(),
			program.getStartDate(),
			program.getEndDate(),
			program.getRules(),
			program.getPreparation(),
			program.getContactEmail(),
			timetables);
	}
}
