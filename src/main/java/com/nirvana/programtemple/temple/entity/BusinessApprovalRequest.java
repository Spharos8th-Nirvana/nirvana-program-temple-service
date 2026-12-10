package com.nirvana.programtemple.temple.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import com.nirvana.programtemple.common.exception.BusinessException;
import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;
import com.nirvana.programtemple.temple.exception.TempleErrorCode;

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
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사업자 수동 승인 신청 (DDL businessApprovalRequests)
// 1차 자동 검증(외부 API)은 하지 않고 모든 신청을 관리자가 직접 승인한다. DB 는 바꾸지 않는다 (12/03 auth 담당과 결정)
// pendingOperatorUuid 는 DB 가 계산하는 칸이라 엔티티에 두지 않는다 (운영자당 대기 1건 유니크 키)
@Entity
@Table(name = "businessApprovalRequests", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BusinessApprovalRequest {

	// [임의] 자동 검증을 부르지 않아 맞는 값이 없다. NOT NULL 칸을 채우려고 UNSUPPORTED 로 고정한다
	private static final ApiFailureType MANUAL_ONLY = ApiFailureType.UNSUPPORTED;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String operatorUuid;

	@Enumerated(EnumType.STRING)
	private RegistrationType registrationType;

	private String registrationNumber;

	private String businessName;

	private String representativeName;

	private LocalDate openingDate;

	@Enumerated(EnumType.STRING)
	private ApiFailureType apiFailureType;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String certificateMediaUuid;

	@Enumerated(EnumType.STRING)
	private ApprovalStatus status;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String reviewerUuid;

	private LocalDateTime reviewedAt;

	private String rejectReason;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@Builder
	private BusinessApprovalRequest(String operatorUuid, RegistrationType registrationType,
		String registrationNumber, String businessName, String representativeName, LocalDate openingDate,
		String certificateMediaUuid) {
		this.uuid = UUID.randomUUID().toString();
		this.operatorUuid = operatorUuid;
		this.registrationType = registrationType;
		this.registrationNumber = registrationNumber;
		this.businessName = businessName;
		this.representativeName = representativeName;
		this.openingDate = openingDate;
		this.certificateMediaUuid = certificateMediaUuid;
		this.apiFailureType = MANUAL_ONLY;
		this.status = ApprovalStatus.PENDING;
	}

	// Auth 가 같은 가입 신청을 다시 보냈는지 판단한다 (신청 내용이 모두 같으면 true)
	public boolean hasSameApplicationAs(BusinessApprovalRequest other) {
		return Objects.equals(operatorUuid, other.operatorUuid)
			&& registrationType == other.registrationType
			&& Objects.equals(registrationNumber, other.registrationNumber)
			&& Objects.equals(businessName, other.businessName)
			&& Objects.equals(representativeName, other.representativeName)
			&& Objects.equals(openingDate, other.openingDate)
			&& Objects.equals(certificateMediaUuid, other.certificateMediaUuid);
	}

	public void approve(String reviewerUuid) {
		review(ApprovalStatus.APPROVED, reviewerUuid);
	}

	public void reject(String reviewerUuid, String rejectReason) {
		review(ApprovalStatus.REJECTED, reviewerUuid);
		this.rejectReason = rejectReason;
	}

	// 대기 중인 신청만 처리한다. 이미 처리된 신청을 다시 승인·반려하지 않는다
	private void review(ApprovalStatus result, String reviewerUuid) {
		if (status != ApprovalStatus.PENDING) {
			throw new BusinessException(TempleErrorCode.APPROVAL_REQUEST_ALREADY_REVIEWED);
		}
		this.status = result;
		this.reviewerUuid = reviewerUuid;
		this.reviewedAt = UtcDateTimes.now();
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
