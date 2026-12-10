package com.nirvana.programtemple.passport.entity;

import java.time.LocalDateTime;

import com.nirvana.programtemple.common.persistence.ColumnTypes;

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
// [미구현] 발급(생성)은 BookingCompleted 소비와 함께 만든다. 지금은 읽기만 한다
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
}
