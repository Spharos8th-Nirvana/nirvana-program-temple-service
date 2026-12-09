package com.nirvana.programtemple.temple.entity;

import static com.nirvana.programtemple.common.util.PatchValues.orKeep;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import org.hibernate.annotations.SQLRestriction;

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
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "temples", schema = "nirvana_temple")
@SQLRestriction("deletedAt IS NULL")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Temple {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	private String name;

	// regions.code. 같은 스키마의 기준정보라 코드 값만 들고 있는다
	private String region;

	private String postalCode;

	private String address;

	private String addressDetail;

	private BigDecimal latitude;

	private BigDecimal longitude;

	private String contactNumber;

	// [논의 필요] 에디터 HTML 이 들어오는지, 들어오면 저장 전 Sanitizer 라이브러리 확정 (프론트 담당, 컨벤션 10.5·13)
	@Column(columnDefinition = ColumnTypes.TEXT)
	private String introduction;

	@Column(columnDefinition = ColumnTypes.TEXT)
	private String facilities;

	@Enumerated(EnumType.STRING)
	private TempleStatus status;

	// [미구현] 상태 전환 중 판매 차단 플래그. 상태 변경 이벤트 흐름을 만들 때 쓴다
	private Boolean statusChanging;

	private Integer maxConcurrentCapacity;

	// 1차 자동 검증을 하지 않아 지금은 항상 null 이다. 사업자 정보는 businessApprovalRequestUuid 로만 연결한다 (12/03 결정)
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String businessVerificationUuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String businessApprovalRequestUuid;

	// 지금 적용 중인 취소·환불 정책 묶음 (#72)
	@Column(columnDefinition = ColumnTypes.UUID)
	private String activePolicySetUuid;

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
	private Temple(String name, String region, String postalCode, String address, String addressDetail,
		BigDecimal latitude, BigDecimal longitude, String contactNumber, String introduction, String facilities,
		Integer maxConcurrentCapacity, String businessVerificationUuid, String businessApprovalRequestUuid,
		String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.name = name;
		this.region = region;
		this.postalCode = postalCode;
		this.address = address;
		this.addressDetail = addressDetail;
		this.latitude = latitude;
		this.longitude = longitude;
		this.contactNumber = contactNumber;
		this.introduction = introduction;
		this.facilities = facilities;
		this.maxConcurrentCapacity = maxConcurrentCapacity;
		this.businessVerificationUuid = businessVerificationUuid;
		this.businessApprovalRequestUuid = businessApprovalRequestUuid;
		this.createdBy = createdBy;
		this.status = TempleStatus.PREPARING;
		this.statusChanging = false;
	}

	public void updateInfo(TempleInfoChange change, String operatorUuid) {
		this.name = orKeep(change.name(), name);
		this.region = orKeep(change.region(), region);
		this.postalCode = orKeep(change.postalCode(), postalCode);
		this.address = orKeep(change.address(), address);
		this.addressDetail = orKeep(change.addressDetail(), addressDetail);
		this.latitude = orKeep(change.latitude(), latitude);
		this.longitude = orKeep(change.longitude(), longitude);
		this.contactNumber = orKeep(change.contactNumber(), contactNumber);
		this.introduction = orKeep(change.introduction(), introduction);
		this.facilities = orKeep(change.facilities(), facilities);
		this.maxConcurrentCapacity = orKeep(change.maxConcurrentCapacity(), maxConcurrentCapacity);
		this.updatedBy = operatorUuid;
	}

	// 전이 규칙은 TempleStatus.canChangeTo (정책 반영, 12/02 결정)
	public void changeStatus(TempleStatus newStatus, String operatorUuid) {
		if (!status.canChangeTo(newStatus)) {
			throw new BusinessException(TempleErrorCode.INVALID_TEMPLE_STATUS_TRANSITION);
		}
		this.status = newStatus;
		this.updatedBy = operatorUuid;
	}

	// 취소·환불 정책 새 버전을 적용 중인 것으로 둔다
	public void activatePolicySet(String policySetUuid, String operatorUuid) {
		this.activePolicySetUuid = policySetUuid;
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
