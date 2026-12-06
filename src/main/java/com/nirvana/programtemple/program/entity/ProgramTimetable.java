package com.nirvana.programtemple.program.entity;

import java.time.LocalDateTime;
import java.time.LocalTime;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 프로그램 하루 일정표 한 줄. 수정은 프로그램 단위로 통째 교체한다 (12/2 결정, #40)
// 통째로 지우고 다시 넣으므로 uuid·deletedAt·updatedBy 가 없다
@Entity
@Table(name = "programTimetables", schema = "nirvana_program")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProgramTimetable {

	// CK_programTimetables_dayNo. 당일형(0박)은 1일차만 있다
	private static final int FIRST_DAY_NO = 1;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "programId", updatable = false)
	private Program program;

	// null 이면 프로그램 공통 일정. 회차 전용 일정 로직은 아직 없다
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "scheduleId", updatable = false)
	private ProgramSchedule schedule;

	private Integer dayNo;

	// TIME 은 한국 시각 그대로 저장한다 (컨벤션 08). "05:00 예불"은 05:00
	private LocalTime startTime;

	private LocalTime endTime;

	private String title;

	private String description;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	@Builder
	private ProgramTimetable(Program program, Integer dayNo, LocalTime startTime, LocalTime endTime,
		String title, String description, String createdBy) {
		this.program = program;
		this.dayNo = dayNo;
		this.startTime = startTime;
		this.endTime = endTime;
		this.title = title;
		this.description = description;
		this.createdBy = createdBy;
		validate();
	}

	// 마지막 일차는 박수 + 1 (1박 2일이면 2일차까지)
	public static int lastDayNo(int nights) {
		return nights + FIRST_DAY_NO;
	}

	// 설계안 5장 1·2번. [임의] 자정을 넘는 활동은 없다고 보고 시작 < 끝만 허용한다
	private void validate() {
		if (dayNo == null || dayNo < FIRST_DAY_NO || dayNo > lastDayNo(program.getNights())) {
			throw new BusinessException(ProgramErrorCode.INVALID_TIMETABLE);
		}
		if (startTime == null || endTime == null || !startTime.isBefore(endTime)) {
			throw new BusinessException(ProgramErrorCode.INVALID_TIMETABLE);
		}
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
	}
}
