package com.nirvana.programtemple.program.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

class ProgramScheduleTest {

	private static final String OPERATOR_UUID = UUID.randomUUID().toString();
	private static final LocalDate DAY = LocalDate.of(2027, 1, 10);
	private static final LocalTime TWO_PM = LocalTime.of(14, 0);
	private static final LocalTime SIX_PM = LocalTime.of(18, 0);

	@Test
	void slotLock_followsDdlFormat() {
		ScheduleSlot slot = ScheduleSlot.of(DAY, DAY, TWO_PM, SIX_PM);

		assertThat(slot.toSlotLock()).isEqualTo("2027-01-10T14:00:00").hasSize(19);
	}

	@Test
	void slot_rejectsEndDateBeforeStartDate() {
		assertInvalidPeriod(() -> ScheduleSlot.of(DAY, DAY.minusDays(1), TWO_PM, SIX_PM));
	}

	@Test
	void slot_rejectsSameDayEndTimeNotAfterStartTime() {
		assertInvalidPeriod(() -> ScheduleSlot.of(DAY, DAY, SIX_PM, TWO_PM));
	}

	@Test
	void slot_allowsEarlierEndTimeOnLaterDay() {
		ScheduleSlot overnight = ScheduleSlot.of(DAY, DAY.plusDays(1), SIX_PM, TWO_PM);

		assertThat(overnight.getOperationEndDate()).isEqualTo(DAY.plusDays(1));
	}

	@Test
	void changeStatus_bumpsSaleVersionOnlyWhenSellabilityChanges() {
		ProgramSchedule schedule = schedule();

		schedule.changeStatus(ProgramScheduleStatus.SUSPENDED, OPERATOR_UUID);
		assertThat(schedule.getSaleVersion()).isEqualTo(2);

		schedule.changeStatus(ProgramScheduleStatus.INACTIVE, OPERATOR_UUID);
		assertThat(schedule.getSaleVersion()).isEqualTo(2);

		schedule.changeStatus(ProgramScheduleStatus.ACTIVE, OPERATOR_UUID);
		assertThat(schedule.getSaleVersion()).isEqualTo(3);
	}

	@Test
	void delete_releasesSlotLock() {
		ProgramSchedule schedule = schedule();

		schedule.delete(OPERATOR_UUID);

		assertThat(schedule.getDeletedAt()).isNotNull();
		assertThat(schedule.getSlotLock()).isNull();
	}

	private static ProgramSchedule schedule() {
		return ProgramSchedule.builder()
			.slot(ScheduleSlot.of(DAY, DAY, TWO_PM, SIX_PM))
			.maxCapacity(20)
			.createdBy(OPERATOR_UUID)
			.build();
	}

	private static void assertInvalidPeriod(Runnable action) {
		assertThatThrownBy(action::run)
			.isInstanceOf(BusinessException.class)
			.extracting(e -> ((BusinessException)e).getErrorCode())
			.isEqualTo(ProgramErrorCode.INVALID_SCHEDULE_PERIOD);
	}
}
