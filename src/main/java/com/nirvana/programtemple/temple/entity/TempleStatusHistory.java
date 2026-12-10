package com.nirvana.programtemple.temple.entity;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사찰 상태 변경 이력. 쌓기만 하고 고치지 않는다
@Entity
@Table(name = "templeStatusHistories", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TempleStatusHistory {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	private Long templeId;

	// 최초 등록이면 null
	@Enumerated(EnumType.STRING)
	private TempleStatus previousStatus;

	@Enumerated(EnumType.STRING)
	private TempleStatus newStatus;

	@Enumerated(EnumType.STRING)
	private StatusChangerType changedByType;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String changedBy;

	private LocalDateTime createdAt;

	private TempleStatusHistory(Long templeId, TempleStatus previousStatus, TempleStatus newStatus,
		StatusChangerType changedByType, String changedBy) {
		this.templeId = templeId;
		this.previousStatus = previousStatus;
		this.newStatus = newStatus;
		this.changedByType = changedByType;
		this.changedBy = changedBy;
	}

	// [권한] 요청자가 실제 OWNER 인지는 아직 확인하지 않는다
	public static TempleStatusHistory byOwner(Long templeId, TempleStatus previousStatus, TempleStatus newStatus,
		String ownerUuid) {
		return new TempleStatusHistory(templeId, previousStatus, newStatus, StatusChangerType.OWNER, ownerUuid);
	}

	// 플랫폼 관리자가 바꾼 이력
	// [권한] 요청자가 SUPER_ADMIN 같은 세부 역할인지는 아직 확인하지 않는다
	public static TempleStatusHistory byAdmin(Long templeId, TempleStatus previousStatus, TempleStatus newStatus,
		String adminUuid) {
		return new TempleStatusHistory(templeId, previousStatus, newStatus, StatusChangerType.ADMIN, adminUuid);
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
	}
}
