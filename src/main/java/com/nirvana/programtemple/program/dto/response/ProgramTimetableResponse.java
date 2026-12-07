package com.nirvana.programtemple.program.dto.response;

import static com.nirvana.programtemple.program.dto.request.ProgramInputLimits.TIME_PATTERN;

import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.nirvana.programtemple.program.entity.ProgramTimetable;

// 일정표 한 줄. 시각은 한국 시각 "HH:mm"
public record ProgramTimetableResponse(
	Integer dayNo,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime startTime,
	@JsonFormat(pattern = TIME_PATTERN) LocalTime endTime,
	String title,
	String description
) {

	private static final Comparator<ProgramTimetable> DISPLAY_ORDER =
		Comparator.comparing(ProgramTimetable::getDayNo).thenComparing(ProgramTimetable::getStartTime);

	public static ProgramTimetableResponse from(ProgramTimetable timetable) {
		return new ProgramTimetableResponse(
			timetable.getDayNo(),
			timetable.getStartTime(),
			timetable.getEndTime(),
			timetable.getTitle(),
			timetable.getDescription());
	}

	// 일차 → 시작 시각 순으로 정렬해 바꾼다
	public static List<ProgramTimetableResponse> listOf(List<ProgramTimetable> timetables) {
		return timetables.stream()
			.sorted(DISPLAY_ORDER)
			.map(ProgramTimetableResponse::from)
			.toList();
	}
}
