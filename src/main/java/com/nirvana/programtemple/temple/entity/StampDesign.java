package com.nirvana.programtemple.temple.entity;

import java.time.LocalDateTime;
import java.util.UUID;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 스탬프 도안의 한 버전. 바꿀 때마다 새 행을 만들고 이전 행은 DISABLED 로 남긴다
// 이미 발급된 스탬프가 이 행의 uuid 를 가리키므로 행·이미지를 지우지 않는다
// activeTempleId(생성 컬럼)는 매핑하지 않는다. DB 가 "사찰당 ACTIVE 1개"를 지킨다
@Entity
@Table(name = "stampTemplateVersions", schema = "nirvana_temple")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StampDesign {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	@Column(updatable = false)
	private Long templeId;

	@Column(updatable = false)
	private Integer versionNo;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String mediaUuid;

	private String name;

	private String description;

	@Enumerated(EnumType.STRING)
	private StampDesignStatus status;

	private String changeReason;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String updatedBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	private LocalDateTime updatedAt;

	@Builder
	private StampDesign(Long templeId, Integer versionNo, String mediaUuid, String name, String description,
		String changeReason, String createdBy) {
		this.uuid = UUID.randomUUID().toString();
		this.templeId = templeId;
		this.versionNo = versionNo;
		this.mediaUuid = mediaUuid;
		this.name = name;
		this.description = description;
		this.changeReason = changeReason;
		this.createdBy = createdBy;
		this.status = StampDesignStatus.DRAFT;
	}

	// 초안일 때만 내용을 바꾼다. 상태 확인은 서비스가 한다
	public void updateDraft(String mediaUuid, String name, String description, String changeReason,
		String operatorUuid) {
		this.mediaUuid = mediaUuid;
		this.name = name;
		this.description = description;
		this.changeReason = changeReason;
		this.updatedBy = operatorUuid;
	}

	public void activate(String operatorUuid) {
		this.status = StampDesignStatus.ACTIVE;
		this.updatedBy = operatorUuid;
	}

	public void disable(String operatorUuid) {
		this.status = StampDesignStatus.DISABLED;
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
