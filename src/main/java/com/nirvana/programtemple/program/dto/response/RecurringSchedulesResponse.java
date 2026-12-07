package com.nirvana.programtemple.program.dto.response;

import java.time.LocalDate;
import java.util.List;

// 반복 등록 결과. 이미 같은 시작 시각의 회차가 있거나 지난 시각인 날은 건너뛰고 skippedDates 로 알려준다
public record RecurringSchedulesResponse(
	List<ProgramScheduleResponse> created,
	List<LocalDate> skippedDates
) {
}
