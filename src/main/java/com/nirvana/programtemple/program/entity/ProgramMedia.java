package com.nirvana.programtemple.program.entity;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 프로그램 이미지 연결 한 줄. 파일은 Media 가 갖고 여기는 연결 정보만 둔다 (PRG-I-001)
// 수정은 프로그램 단위로 통째 교체한다. 삭제는 행째 지운다 (PRG-I-004)
@Entity
@Table(name = "programMedia", schema = "nirvana_program")
@IdClass(ProgramMediaId.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProgramMedia {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String mediaUuid;

	@Id
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "programId", updatable = false)
	private Program program;

	// 화면에 바로 쓰는 주소. uuid 만으로는 확장자를 몰라 같이 저장한다 (12/08 결정)
	private String mediaUrl;

	private Integer sortOrder;

	// 대표 이미지 여부. 프로그램당 한 장 (UK_programMedia_thumbnail)
	private Boolean thumbnailed;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String createdBy;

	@Column(updatable = false)
	private LocalDateTime createdAt;

	@Builder
	private ProgramMedia(String mediaUuid, Program program, String mediaUrl, Integer sortOrder, boolean thumbnailed,
		String createdBy) {
		this.mediaUuid = mediaUuid;
		this.program = program;
		this.mediaUrl = mediaUrl;
		this.sortOrder = sortOrder;
		this.thumbnailed = thumbnailed;
		this.createdBy = createdBy;
	}

	@PrePersist
	void onCreate() {
		this.createdAt = UtcDateTimes.now();
	}
}
