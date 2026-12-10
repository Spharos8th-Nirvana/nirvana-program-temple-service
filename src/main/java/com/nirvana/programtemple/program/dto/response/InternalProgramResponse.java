package com.nirvana.programtemple.program.dto.response;

import java.time.LocalDate;

import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramStatus;

// 다른 서비스(예약 등)에 주는 프로그램 정보. 화면용 응답과 달리 예약 판단에 필요한 값만 담는다
public record InternalProgramResponse(
	String programUuid,
	String templeUuid,
	String name,
	ProgramCategory category,
	Integer adultPrice,
	Integer youthPrice,
	Integer nights,
	ProgramStatus status,
	boolean adminSuspended,
	LocalDate startDate,
	LocalDate endDate) {

	public static InternalProgramResponse from(Program program) {
		return new InternalProgramResponse(program.getUuid(), program.getTempleUuid(), program.getName(),
			program.getCategory(), program.getAdultPrice(), program.getYouthPrice(), program.getNights(),
			program.getStatus(), Boolean.TRUE.equals(program.getAdminSuspended()), program.getStartDate(),
			program.getEndDate());
	}
}
