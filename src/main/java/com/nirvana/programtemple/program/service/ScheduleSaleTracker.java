package com.nirvana.programtemple.program.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.time.KstDateTimes;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSale;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

import lombok.RequiredArgsConstructor;

// 변경 전후의 회차 판매 가능 여부를 비교해, 바뀐 회차만 saleVersion 을 올리고 ScheduleSaleStatusChanged 를 남긴다
// 프로그램·사찰 단위 변경은 소속 회차마다 따로 보낸다 (D-16 A, PRG-X-014)
// 쓰는 법: 바꾸기 전에 capture → 업무 변경 → publishChanges. 같은 트랜잭션 안에서 부른다
// [임의] 이미 끝난(퇴실일이 오늘 전) 회차는 예약이 더 생기지 않으므로 다시 계산하지 않는다
@Component
@RequiredArgsConstructor
public class ScheduleSaleTracker {

	private final TempleGateRepository gateRepository;
	private final ProgramScheduleRepository scheduleRepository;
	private final ProgramEventRecorder eventRecorder;

	public ScheduleSale current(ProgramSchedule schedule) {
		Program program = schedule.getProgram();
		return ScheduleSale.of(program, schedule,
			gateRepository.findById(program.getTempleUuid()).orElse(null));
	}

	public Map<ProgramSchedule, ScheduleSale> captureOne(ProgramSchedule schedule) {
		Map<ProgramSchedule, ScheduleSale> before = new LinkedHashMap<>();
		before.put(schedule, current(schedule));
		return before;
	}

	public Map<ProgramSchedule, ScheduleSale> captureProgram(Program program) {
		return capture(scheduleRepository.findNotEndedOfProgram(program, KstDateTimes.today()));
	}

	public Map<ProgramSchedule, ScheduleSale> captureTemple(String templeUuid) {
		return capture(scheduleRepository.findNotEndedOfTemple(templeUuid, KstDateTimes.today()));
	}

	public void publishChanges(Map<ProgramSchedule, ScheduleSale> before) {
		before.forEach((schedule, previous) -> {
			ScheduleSale now = current(schedule);
			if (now.bookable() != previous.bookable()) {
				schedule.increaseSaleVersion();
				eventRecorder.recordScheduleSaleStatusChanged(schedule, now);
			}
		});
	}

	private Map<ProgramSchedule, ScheduleSale> capture(List<ProgramSchedule> schedules) {
		Map<ProgramSchedule, ScheduleSale> before = new LinkedHashMap<>();
		schedules.forEach(schedule -> before.put(schedule, current(schedule)));
		return before;
	}
}
