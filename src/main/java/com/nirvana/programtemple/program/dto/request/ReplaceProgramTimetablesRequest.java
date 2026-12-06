package com.nirvana.programtemple.program.dto.request;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIMETABLE_DAY_NO_MIN;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIMETABLE_DESCRIPTION_MAX;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIMETABLE_TITLE_MAX;
import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramTimetable;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// PUT: 프로그램 공통 일정표 전체를 이 목록으로 바꾼다. 빈 배열이면 일정표를 비운다 (설계안 5장 4·5번)
// 일차 범위(박수+1 까지)·시각 순서·최대 줄 수는 서비스와 엔티티가 확인한다 (INVALID_TIMETABLE)
public record ReplaceProgramTimetablesRequest(
	@NotNull List<@NotNull @Valid Item> items
) {

	public record Item(
		@NotNull @Min(TIMETABLE_DAY_NO_MIN) Integer dayNo,
		@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
		@NotNull @JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
		@NotBlank @Size(max = TIMETABLE_TITLE_MAX) String title,
		@Size(max = TIMETABLE_DESCRIPTION_MAX) String description
	) {

		public ProgramTimetable toEntity(Program program, String operatorUuid) {
			return ProgramTimetable.builder()
				.program(program)
				.dayNo(dayNo)
				.startTime(startTime)
				.endTime(endTime)
				.title(title)
				.description(description)
				.createdBy(operatorUuid)
				.build();
		}
	}
}
