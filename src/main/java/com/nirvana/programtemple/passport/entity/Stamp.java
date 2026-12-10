package com.nirvana.programtemple.passport.entity;

import java.time.LocalDateTime;
import java.util.UUID;

import com.nirvana.programtemple.common.persistence.ColumnTypes;
import com.nirvana.programtemple.common.time.UtcDateTimes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 받은 스탬프 (DDL stamps). 사용자·사찰당 1개이고, 발급 당시의 도안 이름·파일을 그대로 보관한다
@Entity
@Table(name = "stamps", schema = "nirvana_passport")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Stamp {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String uuid;

	private Long passportId;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String userUuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String stampTemplateVersionUuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String templeUuid;

	private String templateName;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String mediaUuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String bookingUuid;

	@Column(columnDefinition = ColumnTypes.UUID, updatable = false)
	private String sourceEventId;

	private LocalDateTime issuedAt;

	private Stamp(UserPassport passport, StampTemplateReference template, String bookingUuid, String sourceEventId) {
		this.uuid = UUID.randomUUID().toString();
		this.passportId = passport.getId();
		this.userUuid = passport.getUserUuid();
		this.stampTemplateVersionUuid = template.getTemplateUuid();
		this.templeUuid = template.getTempleUuid();
		this.templateName = template.getName();
		this.mediaUuid = template.getMediaUuid();
		this.bookingUuid = bookingUuid;
		this.sourceEventId = sourceEventId;
		this.issuedAt = UtcDateTimes.now();
	}

	// 발급 순간의 도안 이름·파일을 스탬프에 복사해 만든다. 이후 도안이 바뀌어도 이 스탬프는 그대로다
	public static Stamp issue(UserPassport passport, StampTemplateReference template, String bookingUuid,
		String sourceEventId) {
		return new Stamp(passport, template, bookingUuid, sourceEventId);
	}
}
