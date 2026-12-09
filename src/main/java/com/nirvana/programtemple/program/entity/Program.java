package com.nirvana.programtemple.program.entity;

import static com.nirvana.programtemple.common.util.PatchValues.orKeep;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.SQLRestriction;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.program.exception.ProgramErrorCode;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "programs", schema = "nirvana_program")
@SQLRestriction("deletedAt IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Program {

	// DDL 기본값
	private static final int DEFAULT_NIGHTS = 0;
	private static final boolean DEFAULT_LANGUAGE_SUPPORT = false;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	// 다른 스키마(nirvana_temple)의 사찰이라 외래키 없이 UUID 만 가진다
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String templeUuid;

	private String name;

	@Enumerated(EnumType.STRING)
	private ProgramCategory category;

	@Column(columnDefinition = ColumnTypes.TEXT)
	private String description;

	// 한 줄 소개 (12/2 결정, 상세 화면용)
	private String summary;

	private Integer adultPrice;

	private Integer youthPrice;

	private Integer nights;

	// 자유 문자열(예: 채식/일반식). enum 으로 막지 않고 화면이 예시 문구를 보여 준다 (12/07 결정)
	private String dietType;

	private Boolean languageSupport;

	@Enumerated(EnumType.STRING)
	private ProgramStatus status;

	private Boolean adminSuspended;

	// 관리자 운영 중지 사유 (와이어프레임 관리자 5. 프로그램 관리 "조치 사유")
	private String adminSuspendReason;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String adminSuspendedBy;

	private LocalDateTime adminSuspendedAt;

	// [12/6 수연 '일주일'정책 추가] 오픈 = 처음 판매(ACTIVE)로 바꾼 순간. NULL 이면 오픈 전 (결정 0015)
	private LocalDateTime openedAt;

	// 자유 문자열(예: 상, 중, 하). enum 으로 막지 않고 화면이 예시 문구를 보여 준다 (12/07 결정)
	private String intensity;

	private LocalDate startDate;

	// null 이면 상시 운영
	private LocalDate endDate;

	@Column(columnDefinition = ColumnTypes.TEXT)
	private String rules;

	// 준비물 (12/2 결정)
	@Column(columnDefinition = ColumnTypes.TEXT)
	private String preparation;

	// 문의 이메일. 공개 상세에 노출되므로 사찰 공용 주소를 권장한다 (12/2 결정)
	private String contactEmail;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String updatedBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	private LocalDateTime deletedAt;

	@Version
	private Integer version;

	@Builder
	private Program(String templeUuid, String name, ProgramCategory category, String description, String summary,
		Integer adultPrice, Integer youthPrice, Integer nights, String dietType, Boolean languageSupport,
		String intensity, LocalDate startDate, LocalDate endDate, String rules, String preparation,
		String contactEmail, String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.templeUuid = templeUuid;
		this.name = name;
		this.category = category;
		this.description = description;
		this.summary = summary;
		this.preparation = preparation;
		this.contactEmail = contactEmail;
		this.adultPrice = adultPrice;
		this.youthPrice = youthPrice;
		this.nights = orKeep(nights, DEFAULT_NIGHTS);
		this.dietType = dietType;
		this.languageSupport = orKeep(languageSupport, DEFAULT_LANGUAGE_SUPPORT);
		this.intensity = intensity;
		this.startDate = startDate;
		this.endDate = endDate;
		this.rules = rules;
		this.createdBy = createdBy;
		this.updatedBy = createdBy;
		this.status = ProgramStatus.SUSPENDED;
		this.adminSuspended = false;
		validatePeriod();
	}

	public void updateInfo(ProgramInfoChange change, String operatorUuid) {
		this.name = orKeep(change.name(), name);
		this.category = orKeep(change.category(), category);
		this.description = orKeep(change.description(), description);
		this.adultPrice = orKeep(change.adultPrice(), adultPrice);
		this.youthPrice = orKeep(change.youthPrice(), youthPrice);
		this.nights = orKeep(change.nights(), nights);
		this.dietType = orKeep(change.dietType(), dietType);
		this.languageSupport = orKeep(change.languageSupport(), languageSupport);
		this.intensity = orKeep(change.intensity(), intensity);
		this.startDate = orKeep(change.startDate(), startDate);
		this.endDate = change.clearEndDate() ? null : orKeep(change.endDate(), endDate);
		this.rules = orKeep(change.rules(), rules);
		this.summary = orKeep(change.summary(), summary);
		this.preparation = orKeep(change.preparation(), preparation);
		this.contactEmail = orKeep(change.contactEmail(), contactEmail);
		this.updatedBy = operatorUuid;
		validatePeriod();
	}

	// 관리자가 강제 중지한 프로그램은 운영자가 다시 판매할 수 없다 (DDL adminSuspended)
	public void changeStatus(ProgramStatus newStatus, String operatorUuid) {
		if (newStatus == ProgramStatus.ACTIVE && adminSuspended) {
			throw new BusinessException(ProgramErrorCode.PROGRAM_ADMIN_SUSPENDED);
		}
		if (newStatus == ProgramStatus.ACTIVE && openedAt == null) {
			this.openedAt = UtcDateTimes.now();
		}
		this.status = newStatus;
		this.updatedBy = operatorUuid;
	}

	// 관리자 운영 중지. 판매 목록·신규 예약에서 빠진다. 기존 예약은 유지 (정책: 판매 중지는 신규 예약만 막는다)
	public void suspendByAdmin(String reason, String adminUuid) {
		this.adminSuspended = true;
		this.adminSuspendReason = reason;
		this.adminSuspendedBy = adminUuid;
		this.adminSuspendedAt = UtcDateTimes.now();
	}

	// 관리자 운영 재개. 운영자가 켠 상태(ACTIVE)였다면 바로 다시 판매된다
	public void resumeByAdmin() {
		this.adminSuspended = false;
		this.adminSuspendReason = null;
		this.adminSuspendedBy = null;
		this.adminSuspendedAt = null;
	}

	// 이미지만 바뀌어도 version 이 올라가야 카탈로그가 새 대표 이미지를 반영한다
	public void markImagesChanged(String operatorUuid) {
		this.updatedBy = operatorUuid;
		this.updatedAt = UtcDateTimes.now();
	}

	// 행을 지우기 직전에 표시한다. 삭제 이벤트(deleted=true)를 만들 때만 쓴다 (결정 0015, 소프트 삭제는 SUSPENDED)
	public void markDeleted(String operatorUuid) {
		this.deletedAt = UtcDateTimes.now();
		this.updatedBy = operatorUuid;
	}

	// [임의] 운영 기간은 시작일이 종료일보다 늦을 수 없다. DDL 에는 이 제약이 없다
	private void validatePeriod() {
		if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
			throw new BusinessException(ProgramErrorCode.INVALID_PROGRAM_PERIOD);
		}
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
