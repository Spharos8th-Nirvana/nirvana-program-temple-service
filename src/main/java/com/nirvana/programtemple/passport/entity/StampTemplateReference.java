package com.nirvana.programtemple.passport.entity;

import com.nirvana.programtemple.common.persistence.ColumnTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 사찰의 활성 도안 사본 (DDL stampTemplateReferences). 스탬프를 발급할 때 이 사본의 이름·파일을 스탬프에 복사한다
// temple 의 StampTemplateActivated 이벤트로만 채운다. sourceVersion 이 더 큰 변경만 반영해 순서가 뒤바뀐 이벤트를 무시한다
// updatedAt 은 DB 가 채운다
@Entity
@Table(name = "stampTemplateReferences", schema = "nirvana_passport")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StampTemplateReference {

	@Id
	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String templeUuid;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String templateUuid;

	private String name;

	@Column(columnDefinition = ColumnTypes.UUID)
	private String mediaUuid;

	private Long sourceVersion;

	private StampTemplateReference(String templeUuid) {
		this.templeUuid = templeUuid;
	}

	public static StampTemplateReference of(String templeUuid, String templateUuid, String name, String mediaUuid,
		long sourceVersion) {
		StampTemplateReference reference = new StampTemplateReference(templeUuid);
		reference.copy(templateUuid, name, mediaUuid, sourceVersion);
		return reference;
	}

	// 이미 반영한 것보다 새 변경일 때만 덮어쓴다. 반영했으면 true
	public boolean applyIfNewer(String templateUuid, String name, String mediaUuid, long sourceVersion) {
		if (sourceVersion <= this.sourceVersion) {
			return false;
		}
		copy(templateUuid, name, mediaUuid, sourceVersion);
		return true;
	}

	private void copy(String templateUuid, String name, String mediaUuid, long sourceVersion) {
		this.templateUuid = templateUuid;
		this.name = name;
		this.mediaUuid = mediaUuid;
		this.sourceVersion = sourceVersion;
	}
}
