package com.nirvana.programtemple.program.dto.response;

import java.time.LocalDate;
import java.util.List;

import com.nirvana.programtemple.program.client.ActiveCancellationPolicy;
import com.nirvana.programtemple.program.client.TempleBrief;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;

// 일반 사용자용 상세. 판매 상태·관리자 중지 정보는 내보내지 않는다
public record ProgramDetailResponse(
	String programUuid,
	String templeUuid,
	TempleBrief temple,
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
	List<ProgramTimetableResponse> timetables,
	List<ProgramImageResponse> images,
	// 사찰의 활성 취소·환불 정책 (사찰 소유). 아직 등록하지 않았으면 null
	ActiveCancellationPolicy cancellationPolicy
) {

	// temple: 상세 화면의 사찰명·주소·전화 (와이어프레임 프로그램 상세). 사찰이 없으면 null
	public static ProgramDetailResponse from(Program program, TempleBrief temple,
		List<ProgramTimetableResponse> timetables, List<ProgramImageResponse> images,
		ActiveCancellationPolicy cancellationPolicy) {
		return new ProgramDetailResponse(
			program.getUuid(),
			program.getTempleUuid(),
			temple,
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
			timetables,
			images,
			cancellationPolicy);
	}
}
