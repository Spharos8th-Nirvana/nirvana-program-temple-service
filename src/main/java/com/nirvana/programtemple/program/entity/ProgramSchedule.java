package com.nirvana.programtemple.program.entity;

import static com.nirvana.programtemple.common.util.PatchValues.orKeep;

import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.SQLRestriction;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 프로그램의 자식(회차). 좌석 점유 수는 예약 서비스 재고가 가진다
@Entity
@Table(name = "programSchedules", schema = "nirvana_program")
@SQLRestriction("deletedAt IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProgramSchedule {

	// DDL 기본값
	private static final int INITIAL_SALE_VERSION = 1;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 예약 재고의 scheduleUuid 와 같은 값
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "programId", updatable = false)
	private Program program;

	@Embedded
	private ScheduleSlot slot;

	private Integer maxCapacity;

	@Enumerated(EnumType.STRING)
	private ProgramScheduleStatus status;

	private Integer saleVersion;

	// 살아 있는 회차만 값을 가진다. 지우면 null 로 두어 같은 시각을 다시 열 수 있다
	@Column(columnDefinition = ColumnTypes.SLOT_LOCK)
	private String slotLock;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String updatedBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	private LocalDateTime deletedAt;

	@Builder
	private ProgramSchedule(Program program, ScheduleSlot slot, Integer maxCapacity, String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.program = program;
		this.slot = slot;
		this.slotLock = slot.toSlotLock();
		this.maxCapacity = maxCapacity;
		this.status = ProgramScheduleStatus.ACTIVE;
		this.saleVersion = INITIAL_SALE_VERSION;
		this.createdBy = createdBy;
	}

	// 예약이 있는 회차는 날짜·정원을 바꿀 수 없다 (12/02 결정). 예약 확인은 서비스가 ScheduleBookingClient 로 한다
	public void update(ScheduleSlot newSlot, Integer newMaxCapacity, String operatorUuid) {
		this.slot = newSlot;
		this.slotLock = newSlot.toSlotLock();
		this.maxCapacity = orKeep(newMaxCapacity, maxCapacity);
		this.updatedBy = operatorUuid;
	}

	public void changeStatus(ProgramScheduleStatus newStatus, String operatorUuid) {
		this.status = newStatus;
		this.updatedBy = operatorUuid;
	}

	// [12/6 수연 '일주일'정책 추가] 회차의 오픈 = 프로그램 오픈 시각과 회차 등록 시각 중 늦은 쪽. 프로그램이 오픈 전이면 null
	public LocalDateTime openedAt() {
		LocalDateTime programOpenedAt = program.getOpenedAt();
		if (programOpenedAt == null || createdAt == null) {
			return programOpenedAt;
		}
		return programOpenedAt.isAfter(createdAt) ? programOpenedAt : createdAt;
	}

	// 최종 판매 가능 여부(ScheduleSale)가 바뀔 때만 올린다 (PRG-X-014). 판단은 프로그램·사찰 조건까지 보는 서비스가 한다
	public void increaseSaleVersion() {
		this.saleVersion++;
	}

	// 행을 지우기 직전에 표시한다. 삭제 이벤트(판매 불가·deleted=true)를 만들 때만 쓴다 (결정 0015)
	// DDL CK_programSchedules_slotLock: 지운 회차는 slotLock 이 null 이어야 한다
	public void markDeleted(String operatorUuid) {
		this.deletedAt = UtcDateTimes.now();
		this.slotLock = null;
		this.updatedBy = operatorUuid;
	}

	@PrePersist
	void onCreate() {
		LocalDateTime now = UtcDateTimes.now();
		this.createdAt = now;
		this.updatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		this.updatedAt = UtcDateTimes.now();
	}
}
