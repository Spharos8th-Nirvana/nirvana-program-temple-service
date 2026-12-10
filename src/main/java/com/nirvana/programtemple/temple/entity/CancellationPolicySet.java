package com.nirvana.programtemple.temple.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 취소·환불 정책 묶음 한 버전 (TEM-P). 바꾸면 새 행을 만들고 이전 버전은 active 만 끈다
// updatedAt·activeTempleId(생성 칸)는 DB 가 채워서 엔티티에 두지 않는다
@Entity
@Table(name = "cancellationPolicySets", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CancellationPolicySet {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	// 예약이 스냅샷으로 가리키는 policySetUuid
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@Column(updatable = false)
	private Long templeId;

	// 사찰별 1, 2, 3
	@Column(updatable = false)
	private Integer versionNo;

	private Boolean active;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	// 새 버전은 항상 활성으로 만든다
	@Builder
	private CancellationPolicySet(Long templeId, Integer versionNo, String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.templeId = templeId;
		this.versionNo = versionNo;
		this.active = true;
		this.createdBy = createdBy;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
	}
}
