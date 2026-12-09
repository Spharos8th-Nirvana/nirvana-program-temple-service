package com.nirvana.programtemple.temple.entity;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사찰 이미지 연결 한 줄. 파일 본체는 media 서비스가 갖고 여기엔 uuid·주소·순서·대표 여부만 둔다 (TEM-I-001)
// 사찰 단위로 통째 교체하므로 수정 칸이 없다. thumbnailOfTempleId(생성 칸)는 DB 가 채워서 엔티티에 두지 않는다
@Entity
@Table(name = "templeMedia", schema = "nirvana_temple")
@IdClass(TempleMediaId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TempleMedia {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String mediaUuid;

	@Id
	@Column(updatable = false)
	private Long templeId;

	@Enumerated(EnumType.STRING)
	private TempleMediaUsage usageType;

	// 탭 안 순서 (1000 단위)
	private Integer sortOrder;

	// 대표 이미지. 사찰당 하나 (DDL UK_templeMedia_thumbnail)
	private Boolean thumbnailed;

	// 프론트가 보낸 주소. uuid 만으로는 확장자를 몰라 주소를 만들 수 없다 (12/8 결정)
	private String mediaUrl;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	@Builder
	private TempleMedia(String mediaUuid, Long templeId, TempleMediaUsage usageType, Integer sortOrder,
		Boolean thumbnailed, String mediaUrl, String createdBy) {
		this.mediaUuid = mediaUuid;
		this.templeId = templeId;
		this.usageType = usageType;
		this.sortOrder = sortOrder;
		this.thumbnailed = thumbnailed;
		this.mediaUrl = mediaUrl;
		this.createdBy = createdBy;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
	}
}
