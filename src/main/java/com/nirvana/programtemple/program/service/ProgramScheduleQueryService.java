package com.nirvana.programtemple.program.service;

import java.time.LocalDate;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.nirvana.programtemple.common.authorization.OperatorAction;
import com.nirvana.programtemple.common.request.PageQuery;
import com.nirvana.programtemple.common.response.PageResponse;
import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.program.config.ProgramTransactional;
import com.nirvana.programtemple.program.dto.request.ScheduleSearchRequest;
import com.nirvana.programtemple.program.dto.response.ProgramScheduleResponse;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramScheduleStatus;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;

import lombok.RequiredArgsConstructor;

// 회차 조회. 일반 사용자는 판매 중인 프로그램의 판매 중인 회차만, 관리자는 모두 본다
@Service
@RequiredArgsConstructor
@ProgramTransactional(readOnly = true)
public class ProgramScheduleQueryService {

	// 날짜·시작 시각 순
	private static final Sort SCHEDULE_SORT = Sort.by("slot.operationStartDate", "slot.startTime");

	private final ProgramScheduleRepository scheduleRepository;
	private final ProgramReader programReader;
	private final MyTempleResolver myTempleResolver;

	// 사용자에게는 오늘 이후에 시작하는 회차만 보여준다 (12/02 결정)
	// [임의] 기준은 날짜(오늘 포함). 오늘 이미 시작한 회차도 보인다
	// from·to 로 입실일 범위(예: 상세 화면의 한 달)를 줄 수 있다 (PRG-12 조회 기간). from 이 오늘보다 이르면 오늘부터
	public PageResponse<ProgramScheduleResponse> listOnSaleSchedules(UUID programUuid, ScheduleSearchRequest condition,
		PageQuery pageQuery) {
		Program program = programReader.getOnSaleProgram(programUuid);
		LocalDate today = KstDateTimes.today();
		LocalDate from = condition.from() == null || condition.from().isBefore(today) ? today : condition.from();
		return PageResponse.of(
			scheduleRepository.searchByProgramAndStatus(program, ProgramScheduleStatus.ACTIVE, from, condition.to(),
				pageQuery.toPageable(SCHEDULE_SORT)),
			ProgramScheduleResponse::from);
	}

	public PageResponse<ProgramScheduleResponse> listSchedules(UUID programUuid, ScheduleSearchRequest condition,
		PageQuery pageQuery) {
		Program program = programReader.getProgram(programUuid);
		return PageResponse.of(
			scheduleRepository.searchByProgram(program, condition.from(), condition.to(),
				pageQuery.toPageable(SCHEDULE_SORT)),
			ProgramScheduleResponse::from);
	}

	// 운영자: 내 사찰 프로그램의 회차 목록. 모든 상태·지난 회차까지 본다 (#42)
	// from·to 로 입실일 범위를 주면 월 캘린더에 쓸 수 있다 (와이어프레임 Op4)
	public PageResponse<ProgramScheduleResponse> listMySchedules(UUID operatorUuid, UUID programUuid,
		ScheduleSearchRequest condition, PageQuery pageQuery) {
		UUID templeUuid = myTempleResolver.resolve(operatorUuid, OperatorAction.SCHEDULE_READ);
		Program program = programReader.getProgramOfTemple(programUuid, templeUuid);
		return PageResponse.of(
			scheduleRepository.searchByProgram(program, condition.from(), condition.to(),
				pageQuery.toPageable(SCHEDULE_SORT)),
			ProgramScheduleResponse::from);
	}
}
