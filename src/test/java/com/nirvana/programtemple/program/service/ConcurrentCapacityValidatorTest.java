package com.nirvana.programtemple.program.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.entity.Program;
import com.nirvana.programtemple.program.entity.ProgramCategory;
import com.nirvana.programtemple.program.entity.ProgramSchedule;
import com.nirvana.programtemple.program.entity.ScheduleSlot;
import com.nirvana.programtemple.program.entity.TempleGate;
import com.nirvana.programtemple.program.entity.TempleGateStatus;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;
import com.nirvana.programtemple.program.repository.ProgramScheduleRepository;
import com.nirvana.programtemple.program.repository.TempleGateRepository;

@ExtendWith(MockitoExtension.class)
class ConcurrentCapacityValidatorTest {

	private static final String TEMPLE_UUID = UUID.randomUUID().toString();
	private static final LocalDate DAY = LocalDate.of(2027, 1, 10);
	private static final int LIMIT = 30;

	@Mock
	private TempleGateRepository gateRepository;

	@Mock
	private ProgramScheduleRepository scheduleRepository;

	@InjectMocks
	private ConcurrentCapacityValidator validator;

	private final Program program = Program.builder()
		.templeUuid(TEMPLE_UUID)
		.name("템플스테이")
		.category(ProgramCategory.TEMPLE_STAY)
		.adultPrice(30000)
		.youthPrice(20000)
		.rules("이용규칙")
		.createdBy(UUID.randomUUID().toString())
		.build();

	@Test
	void rejectsWhenTempleGateMissing() {
		given(gateRepository.findForUpdate(TEMPLE_UUID)).willReturn(Optional.empty());

		assertRejected(List.of(schedule(DAY, 9, DAY, 12, 10)), ProgramErrorCode.TEMPLE_CAPACITY_NOT_SET);
	}

	@Test
	void rejectsWhenTempleCapacityNotSet() {
		given(gateRepository.findForUpdate(TEMPLE_UUID)).willReturn(Optional.of(gate(null)));

		assertRejected(List.of(schedule(DAY, 9, DAY, 12, 10)), ProgramErrorCode.TEMPLE_CAPACITY_NOT_SET);
	}

	@Test
	void rejectsWhenOverlappingSumExceedsLimit() {
		givenExisting(saved(schedule(DAY, 9, DAY, 12, 20)));

		assertRejected(List.of(schedule(DAY, 11, DAY, 14, 11)), ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED);
	}

	@Test
	void allowsSumEqualToLimit() {
		givenExisting(saved(schedule(DAY, 9, DAY, 12, 20)));

		assertAllowed(List.of(schedule(DAY, 11, DAY, 14, 10)));
	}

	// 10시에 끝나는 회차와 10시에 시작하는 회차는 겹치지 않는다 (D-01 B)
	@Test
	void endTimeEqualToStartTimeDoesNotOverlap() {
		givenExisting(saved(schedule(DAY, 7, DAY, 10, 30)));

		assertAllowed(List.of(schedule(DAY, 10, DAY, 12, 30)));
	}

	// 9~11시, 12~14시는 서로 안 겹치므로 9~14시 새 회차와 동시에 겹치는 것은 한 회차씩뿐이다
	@Test
	void sumsOnlySchedulesOverlappingAtTheSameMoment() {
		givenExisting(saved(schedule(DAY, 9, DAY, 11, 20)), saved(schedule(DAY, 12, DAY, 14, 20)));

		assertAllowed(List.of(schedule(DAY, 9, DAY, 14, 10)));
	}

	// 숙박형은 입실일 시작부터 퇴실일 끝까지 점유한다. 다음 날 아침 당일 회차와 겹친다
	@Test
	void overnightScheduleOccupiesUntilCheckOut() {
		givenExisting(saved(schedule(DAY, 15, DAY.plusDays(1), 11, 25)));

		assertRejected(List.of(schedule(DAY.plusDays(1), 9, DAY.plusDays(1), 12, 10)),
			ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED);
	}

	// 한 번에 여러 회차를 열면 그 회차끼리도 더한다 (반복 등록)
	@Test
	void sumsCandidatesWithEachOther() {
		givenExisting();

		assertRejected(List.of(schedule(DAY, 9, DAY, 12, 20), schedule(DAY, 10, DAY, 13, 20)),
			ProgramErrorCode.CONCURRENT_CAPACITY_EXCEEDED);
	}

	// 수정하는 회차는 DB 의 예전 값과 이중으로 더하지 않는다
	@Test
	void doesNotCountUpdatedScheduleTwice() {
		ProgramSchedule updating = saved(schedule(DAY, 9, DAY, 12, 20));
		givenExisting(updating);

		assertAllowed(List.of(updating));
	}

	private void givenExisting(ProgramSchedule... schedules) {
		given(gateRepository.findForUpdate(TEMPLE_UUID)).willReturn(Optional.of(gate(LIMIT)));
		given(scheduleRepository.findActiveOfTempleBetween(any(), any(), any())).willReturn(List.of(schedules));
	}

	private void assertRejected(List<ProgramSchedule> candidates, ProgramErrorCode errorCode) {
		assertThatThrownBy(() -> validator.validate(TEMPLE_UUID, candidates))
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(errorCode);
	}

	private void assertAllowed(List<ProgramSchedule> candidates) {
		assertThatCode(() -> validator.validate(TEMPLE_UUID, candidates)).doesNotThrowAnyException();
	}

	private static TempleGate gate(Integer limit) {
		return TempleGate.of(TEMPLE_UUID, "사찰", TempleGateStatus.ACTIVE, false, limit, 1);
	}

	private ProgramSchedule schedule(LocalDate startDate, int startHour, LocalDate endDate, int endHour,
		int capacity) {
		return ProgramSchedule.builder()
			.program(program)
			.slot(ScheduleSlot.of(startDate, endDate, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0)))
			.maxCapacity(capacity)
			.createdBy(UUID.randomUUID().toString())
			.build();
	}

	private static long nextId = 1;

	private static ProgramSchedule saved(ProgramSchedule schedule) {
		ReflectionTestUtils.setField(schedule, "id", nextId++);
		return schedule;
	}
}
