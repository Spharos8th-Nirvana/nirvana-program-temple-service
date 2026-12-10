package com.nirvana.programtemple.program.dto.response;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

// 운영자·관리자용 상세. 사용자용 항목에 판매 상태와 관리자 중지 정보를 더한다
// 사찰 응답처럼 한 단계로 펼친 모양이다 (12/02 결정)
public record ProgramManagementResponse(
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
	ProgramStatus status,
	Boolean adminSuspended,
	String adminSuspendReason,
	Instant adminSuspendedAt,
	Instant createdAt,
	Instant updatedAt,
	List<ProgramTimetableResponse> timetables,
	List<ProgramImageResponse> images
) {

	public static ProgramManagementResponse from(Program program, List<ProgramTimetableResponse> timetables,
		List<ProgramImageResponse> images) {
		return new ProgramManagementResponse(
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
			program.getStatus(),
			program.getAdminSuspended(),
			program.getAdminSuspendReason(),
			UtcDateTimes.toInstant(program.getAdminSuspendedAt()),
			UtcDateTimes.toInstant(program.getCreatedAt()),
			UtcDateTimes.toInstant(program.getUpdatedAt()),
			timetables,
			images);
	}
}
