package com.nirvana.programtemple.program.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.response.InternalProgramResponse;
import com.nirvana.programtemple.program.dto.response.InternalScheduleResponse;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramRepository;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

import lombok.RequiredArgsConstructor;

// 다른 서비스(사찰·예약 등)에 프로그램 정보를 알려 주는 창구. 엔티티가 아니라 값만 돌려준다
// InternalProgramController 가 /internal/v1 로 열고, 같은 앱 안의 사찰은 LocalProgramClient 로 직접 부른다 (사찰 쪽이 HTTP 로 바꿀 때까지)
@Service
@RequiredArgsConstructor
@ProgramTransactional(readOnly = true)
public class ProgramInternalService {

	private final ProgramRepository programRepository;
	private final ProgramScheduleRepository scheduleRepository;
	private final ScheduleSaleTracker saleTracker;

	public boolean hasOnSalePrograms(UUID templeUuid) {
		return programRepository.existsOnSaleByTempleUuid(templeUuid.toString());
	}

	// 예약용 프로그램 정보. 상태와 관계없이 준다 (판단은 받는 쪽이 status·adminSuspended 로 한다)
	public InternalProgramResponse getProgram(UUID programUuid) {
		return programRepository.findByUuid(programUuid.toString())
			.map(InternalProgramResponse::from)
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.PROGRAM_NOT_FOUND));
	}

	// 예약용 회차 정보. 폐지·중지 회차도 준다. 최종 판매 가능 여부는 bookable·closeType 으로 알린다
	public InternalScheduleResponse getSchedule(UUID scheduleUuid) {
		ProgramSchedule schedule = scheduleRepository.findByUuid(scheduleUuid.toString())
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.SCHEDULE_NOT_FOUND));
		return InternalScheduleResponse.of(schedule, saleTracker.current(schedule));
	}
}
