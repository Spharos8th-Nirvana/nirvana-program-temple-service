package com.nirvana.programtemple.program.entity;

import static com.nirvana.programtemple.common.util.PatchValues.orKeep;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 회차의 날짜·시각. DATE·TIME 칸이라 한국 현지 값 그대로 둔다 (컨벤션 04)
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ScheduleSlot {

	// DDL slotLock 형식: YYYY-MM-DDTHH:MM:SS (19자)
	private static final DateTimeFormatter SLOT_LOCK_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

	private LocalDate operationStartDate;

	private LocalDate operationEndDate;

	private LocalTime startTime;

	private LocalTime endTime;

	private ScheduleSlot(LocalDate operationStartDate, LocalDate operationEndDate, LocalTime startTime,
		LocalTime endTime) {
		this.operationStartDate = operationStartDate;
		this.operationEndDate = operationEndDate;
		this.startTime = startTime;
		this.endTime = endTime;
	}

	public static ScheduleSlot of(LocalDate operationStartDate, LocalDate operationEndDate, LocalTime startTime,
		LocalTime endTime) {
		ScheduleSlot slot = new ScheduleSlot(operationStartDate, operationEndDate, startTime, endTime);
		slot.validate();
		return slot;
	}

	// 보내지 않은(null) 항목은 기존 값을 쓴 새 슬롯
	public ScheduleSlot change(LocalDate newStartDate, LocalDate newEndDate, LocalTime newStartTime,
		LocalTime newEndTime) {
		return of(
			orKeep(newStartDate, operationStartDate),
			orKeep(newEndDate, operationEndDate),
			orKeep(newStartTime, startTime),
			orKeep(newEndTime, endTime));
	}

	// 같은 프로그램에서 같은 시작 시각의 회차를 막는 키
	public String toSlotLock() {
		return startDateTime().format(SLOT_LOCK_FORMAT);
	}

	public boolean startsBefore(LocalDateTime dateTime) {
		return startDateTime().isBefore(dateTime);
	}

	private LocalDateTime startDateTime() {
		return LocalDateTime.of(operationStartDate, startTime);
	}

	private void validate() {
		// DDL CK_programSchedules_dates
		if (operationEndDate.isBefore(operationStartDate)) {
			throw new BusinessException(ProgramErrorCode.INVALID_SCHEDULE_PERIOD);
		}
		// [임의] 하루짜리 회차는 끝 시각이 시작 시각보다 늦어야 한다. DDL 에는 이 제약이 없다
		boolean sameDay = operationEndDate.isEqual(operationStartDate);
		if (sameDay && !endTime.isAfter(startTime)) {
			throw new BusinessException(ProgramErrorCode.INVALID_SCHEDULE_PERIOD);
		}
	}
}
