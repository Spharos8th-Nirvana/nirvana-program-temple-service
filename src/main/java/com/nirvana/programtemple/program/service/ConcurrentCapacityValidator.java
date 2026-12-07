package com.nirvana.programtemple.program.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

import lombok.RequiredArgsConstructor;

// 사찰 동시간 최대 수용 인원 검증 (D-01 B, TD-04 B)
// 같은 사찰의 판매 중(ACTIVE) 회차 정원을 시각별로 더해, 어느 시각에도 사찰 한도를 넘지 않게 한다
// 숙박형은 입실일 시작 시각부터 퇴실일 끝 시각까지 점유하고, 끝 시각 = 다른 회차 시작 시각이면 겹치지 않는다
// 사찰 사본(templeGates) 행을 잠가 같은 사찰의 회차 개설·변경을 한 줄로 세운다. 프로그램 트랜잭션 안에서 불러야 한다
@Component
@RequiredArgsConstructor
public class ConcurrentCapacityValidator {

	private final TempleGateRepository gateRepository;
	private final ProgramScheduleRepository scheduleRepository;

	// candidates: 새로 열거나 바꾸려는 회차들 (바꾼 값이 이미 들어 있어야 한다). 서로도 합산한다
	public void validate(String templeUuid, List<ProgramSchedule> candidates) {
		if (candidates.isEmpty()) {
			return;
		}
		TempleGate gate = gateRepository.findForUpdate(templeUuid)
			.filter(TempleGate::hasCapacityLimit)
			.orElseThrow(() -> new BusinessException(ProgramErrorCode.TEMPLE_CAPACITY_NOT_SET));

		List<ProgramSchedule> occupying = new ArrayList<>(candidates);
		occupying.addAll(findOthers(templeUuid, candidates));
		for (ProgramSchedule candidate : candidates) {
			if (peakOccupancy(candidate.getSlot(), occupying) > gate.getMaxConcurrentCapacity()) {
				throw new BusinessException(ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED);
			}
		}
	}

	// candidates 를 뺀, 날짜가 겹칠 수 있는 같은 사찰의 판매 중 회차
	private List<ProgramSchedule> findOthers(String templeUuid, List<ProgramSchedule> candidates) {
		LocalDate from = candidates.stream().map(s -> s.getSlot().getOperationStartDate())
			.min(Comparator.naturalOrder()).orElseThrow();
		LocalDate to = candidates.stream().map(s -> s.getSlot().getOperationEndDate())
			.max(Comparator.naturalOrder()).orElseThrow();
		Set<Long> candidateIds = candidates.stream().map(ProgramSchedule::getId)
			.filter(Objects::nonNull)
			.collect(Collectors.toSet());
		return scheduleRepository.findActiveOfTempleBetween(templeUuid, from, to).stream()
			.filter(s -> !candidateIds.contains(s.getId()) && !candidates.contains(s))
			.toList();
	}

	// target 구간에서 동시에 점유하는 정원 합의 최댓값
	// 합이 바뀌는 시각은 어떤 회차가 시작할 때뿐이라, target 시작 시각과 그 안에서 시작하는 회차 시각만 보면 된다
	static int peakOccupancy(ScheduleSlot target, List<ProgramSchedule> occupying) {
		List<ProgramSchedule> overlapping = occupying.stream()
			.filter(s -> s.getSlot().overlaps(target))
			.toList();
		return Stream.concat(Stream.of(target.startDateTime()),
				overlapping.stream().map(s -> s.getSlot().startDateTime()).filter(target::occupiesAt))
			.mapToInt(at -> occupancyAt(at, overlapping))
			.max()
			.orElse(0);
	}

	private static int occupancyAt(LocalDateTime at, List<ProgramSchedule> schedules) {
		return schedules.stream()
			.filter(s -> s.getSlot().occupiesAt(at))
			.mapToInt(ProgramSchedule::getMaxCapacity)
			.sum();
	}
}
